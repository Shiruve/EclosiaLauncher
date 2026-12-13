import 'dart:async';
import 'dart:convert';
import 'dart:io';

import 'package:crypto/crypto.dart';
import 'package:flutter/foundation.dart';
import 'package:path/path.dart' as p;
import 'package:shared_preferences/shared_preferences.dart';

import '../constants/system_folder_names.dart';
import '../eclosia/library_entry.dart';
import '../eclosia/art_repository.dart';
import '../eclosia/integrations.dart';
import '../eclosia/library_repository.dart';
import '../models/game_model.dart';
import '../models/romm_library_game.dart';
import '../models/romm_rom.dart';
import '../models/system_model.dart';
import '../repositories/game_repository.dart';
import '../utils/lifo_semaphore.dart';
import 'file_provider.dart';
import 'romm_provider.dart';

/// Adds remote rows to a normal NeoStation system list without indexing them as files.
class RommLibraryProvider extends ChangeNotifier {
  final RommProvider romm;
  final SystemModel system;
  final Future<bool> Function(String) localExists;
  RommLibraryProvider(
    this.romm,
    this.system, {
    Future<bool> Function(String)? localExists,
  }) : localExists = localExists ?? _exists;

  static Future<bool> _exists(String location) async {
    if (Platform.isAndroid && location.startsWith('content://')) {
      return EclosiaIntegrations.buildExists(location);
    }
    final path = location.startsWith('file://')
        ? Uri.parse(location).toFilePath()
        : location;
    return await File(path).exists() || await Directory(path).exists();
  }

  final Map<String, EclosiaEntry> entries = {};
  final List<RommRom> _remote = [];
  final Map<int, RommLibraryGame> _rows = {};
  final Set<String> _artRequests = {};
  final Set<String> _removedPaths = {};
  final _art = EclosiaArtRepository();
  static final _artGate = LifoSemaphore(4);
  final _files = EclosiaLibraryRepository();
  bool _disposed = false;
  bool _fetching = false;
  bool _loaded = false;
  bool hasMore = false;
  String? error;
  String _scope = '';
  int _epoch = -1;
  Map<String, int> _links = {};
  String get scope => '${romm.serverUrl}|${romm.username}';
  bool get current =>
      !_disposed &&
      romm.isConnected &&
      scope == _scope &&
      romm.idEpoch == _epoch;
  EclosiaEntry? entryFor(GameModel? game) => entries[game?.romPath];
  EclosiaEntry? entryForRemote(int id) =>
      entries.values.where((e) => e.remote?.id == id).firstOrNull;
  List<EclosiaEntry> get builds =>
      entries.values.where((e) => e.nativeBuild && e.local != null).toList();
  Future<void> linkBuild(EclosiaEntry remote, EclosiaEntry local) async {
    if (!current ||
        remote.remote == null ||
        !local.nativeBuild ||
        local.platform != remote.platform) {
      return;
    }
    _links[local.key] = remote.remote!.id;
    final account = _scope;
    final epoch = _epoch;
    final links = jsonEncode(_links);
    final prefs = await SharedPreferences.getInstance();
    if (!current || account != _scope || epoch != _epoch) return;
    await prefs.setString('eclosia.links.$account', links);
  }

  Future<void> fetchMore() async {
    if (_fetching || !romm.isConnected) return;
    _fetching = true;
    final epoch = romm.idEpoch;
    final account = scope;
    try {
      if (_scope != account || _epoch != epoch) {
        _scope = account;
        _epoch = epoch;
        _remote.clear();
        _rows.clear();
        entries.clear();
        _artRequests.clear();
        _loaded = false;
        final prefs = await SharedPreferences.getInstance();
        final raw = jsonDecode(
          prefs.getString('eclosia.links.$account') ?? '{}',
        ) as Map<String, dynamic>;
        _links = raw.map((k, v) => MapEntry(k, (v as num).toInt()));
      }
      error = null;
      await romm.loadPlatforms();
      if (!current) return;
      final ids = romm.platforms
          .where(
            (platform) =>
                canonicalPlatform(platform.slug) ==
                    canonicalPlatform(system.folderName) ||
                canonicalPlatform(platform.fsSlug ?? '') ==
                    canonicalPlatform(system.folderName),
          )
          .map((platform) => platform.id)
          .toList();
      if (ids.isEmpty) {
        hasMore = false;
        _loaded = true;
        return;
      }
      final page = await romm.service.getRomsPage(
        platformIds: ids,
        limit: 100,
        offset: _remote.length,
      );
      if (!current || account != scope || epoch != romm.idEpoch) return;
      final known = {for (final r in _remote) r.id: r};
      for (final r in page.items) {
        known[r.id] = r;
      }
      _remote
        ..clear()
        ..addAll(known.values);
      hasMore = page.items.isNotEmpty && _remote.length < page.total;
      _loaded = true;
    } catch (e) {
      if (current) {
        error = e.toString();
        hasMore = false;
      }
    } finally {
      _fetching = false;
    }
  }

  Future<List<GameModel>> merge(List<GameModel> local) async {
    if (!romm.isConnected || SystemFolderNames.isAggregate(system.folderName)) {
      entries.clear();
      return local;
    }
    if (_scope != scope || _epoch != romm.idEpoch || !_loaded) {
      await fetchMore();
    }
    if (!current) {
      entries.clear();
      return local;
    }
    final locals = <EclosiaEntry>[];
    for (final game in local) {
      final location = game.romPath;
      if (location == null) continue;
      if (_removedPaths.contains(location)) continue;
      final extension = p
          .extension(Uri.decodeComponent(location))
          .toLowerCase();
      final native = ['.nup', '.nutshell'].contains(extension);
      if (native && !await localExists(location)) {
        continue;
      }
      var id = nativeTitleId(game.titleId);
      if (id == null && extension == '.nutshell') {
        try {
          id = frontendTitleId(
            await GameRepository.readLaunchDescriptor(location),
          );
        } catch (_) {}
      }
      locals.add(
        EclosiaEntry(
          key: 'local:$location',
          title: game.name,
          platform: canonicalPlatform(system.folderName),
          local: game,
          system: system,
          titleId: id,
          nativeBuild: native,
        ),
      );
    }
    if (!current) {
      entries.clear();
      return local;
    }
    final merged = mergeLibrary(locals, _remote, _links);
    final resolved = <EclosiaEntry>[];
    for (final entry in merged) {
      if (entry.remote != null &&
          entry.local != null &&
          !entry.nativeBuild &&
          !await localExists(entry.local!.romPath!)) {
        resolved.add(
          EclosiaEntry(
            key: entry.key,
            title: entry.title,
            platform: entry.platform,
            remote: entry.remote,
          ),
        );
      } else {
        resolved.add(entry);
      }
    }
    if (!current) {
      entries.clear();
      return local;
    }
    entries.clear();
    final games = [for (final entry in resolved) _project(entry)];
    notifyListeners();
    return games;
  }

  GameModel _project(EclosiaEntry entry) {
    final game =
        entry.local ??
        _rows.putIfAbsent(entry.remote!.id, () {
          final art = <String, String>{};
          final account = sha256
              .convert(utf8.encode(_scope))
              .toString()
              .substring(0, 16);
          return RommLibraryGame(
            entry.remote!,
            system,
            'romm://$account/${entry.remote!.id}',
            art,
            (kind) => unawaited(_loadArt(entry.remote!, art, kind)),
          );
        });
    entries[game.romPath!] = entry;
    return game;
  }

  Future<void> _loadArt(
    RommRom rom,
    Map<String, String> art,
    String kind,
  ) async {
    final account = _scope;
    final epoch = _epoch;
    final key = '$account/$epoch/${rom.id}/$kind';
    if (!current || !_artRequests.add(key)) return;
    await _artGate.acquire();
    try {
      if (!current || epoch != _epoch || account != _scope) return;
      final paths = <String>[];
      if (kind == 'box2d') {
        paths.addAll(romm.service.tileCoverUrlCandidates(rom));
      } else {
        final detail = await romm.service.getRomDetail(rom.id);
        final metadata = detail?['ss_metadata'] as Map?;
        final path = metadata?[kind == 'fanarts' ? 'fanart_path' : 'logo_path']
            ?.toString();
        if (path != null && path.isNotEmpty) {
          paths.add(
            path.startsWith('/') || path.startsWith('http')
                ? path
                : '/assets/romm/resources/$path',
          );
        }
      }
      for (final path in paths) {
        if (!current || epoch != _epoch || account != _scope) return;
        final bytes = await romm.service.fetchImageBytes(path, quiet: true);
        if (bytes == null || !current || epoch != _epoch || account != _scope) {
          continue;
        }
        final saved = await _art.save('$account/${rom.id}', kind, bytes);
        if (!current || epoch != _epoch || account != _scope) return;
        art[kind] = saved;
        notifyListeners();
        break;
      }
    } catch (_) {
      _artRequests.remove(key);
    } finally {
      _artGate.release();
    }
  }

  Future<void> download(
    EclosiaEntry entry,
    List<String> folders,
    FileProvider images,
  ) async {
    if (!current || entry.remote == null) {
      throw StateError('RomM session changed');
    }
    final epoch = _epoch;
    final result = await romm.downloadRom(
      entry.remote!,
      romFolders: folders,
      fileProvider: images,
      epoch: epoch,
    );
    if (!current || epoch != _epoch) return;
    if (result.status != RommDownloadStatus.completed) {
      throw StateError(result.error.name);
    }
    await romm.onDownloadsSettled?.call(romm.downloadedSystems);
  }

  Future<void> remove(EclosiaEntry entry) async {
    if (!current || entry.remote == null || entry.local == null) {
      throw StateError('No local RomM copy');
    }
    final epoch = _epoch;
    final account = _scope;
    if (entry.nativeBuild) {
      await EclosiaIntegrations.deleteBuild(entry.local!.romPath!);
    } else {
      await _files.removeRomCopy(entry);
    }
    _removedPaths.add(entry.local!.romPath!);
    if (!current || epoch != _epoch || account != _scope) return;
    await romm.forgetLocalDownload(
      romname: entry.local!.romname,
      systemFolder: system.folderName,
    );
  }

  @override
  void dispose() {
    _disposed = true;
    super.dispose();
  }
}
