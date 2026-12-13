import 'dart:async';
import 'dart:convert';
import 'dart:io';

import 'package:flutter/foundation.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../models/romm_rom.dart';
import '../providers/file_provider.dart';
import '../providers/romm_provider.dart';
import '../providers/sqlite_config_provider.dart';
import 'integrations.dart';
import 'library_entry.dart';
import 'library_repository.dart';
import 'scene_state.dart';
import 'art_repository.dart';

class EclosiaLibraryController extends ChangeNotifier {
  final SqliteConfigProvider config;
  final FileProvider images;
  final RommProvider romm;
  final EclosiaLibraryRepository repository;
  final Future<void> Function(EclosiaEntry) launch;
  final Future<bool> Function(EclosiaEntry) confirmDelete;
  final Future<void> Function() chooseLink;
  EclosiaLibraryController(
    this.config,
    this.images,
    this.romm,
    this.repository,
    this.launch,
    this.confirmDelete, {
    required this.chooseLink,
  });

  List<EclosiaEntry> local = [];
  List<RommRom> remote = [];
  List<EclosiaEntry> entries = [];
  String? platform;
  int focus = 0;
  int section = 0;
  int rows = 3;
  bool loading = false;
  bool busy = false;
  bool detail = false;
  bool hasMore = false;
  int actionFocus = 0;
  String? error;
  String buildFolder = '';
  String? background;
  final _art = EclosiaArtRepository();
  final Map<String, Map<String, String>> _remoteArt = {};
  final Map<String, String> _summaries = {};
  SharedPreferences? _prefs;
  Map<String, int> _links = {};
  int _generation = 0;
  bool _disposed = false;
  int? _lastNonce;
  bool _wasConnected = false;
  String _account = '';
  int _epoch = -1;
  Timer? _artDelay;
  String? _parentPlatform;
  final String _session = DateTime.now().microsecondsSinceEpoch.toString();

  String get account => '${romm.serverUrl}|${romm.username}';
  List<String> get platforms => {
    ...local.map((entry) => entry.platform),
    ...romm.platforms.map((p) => canonicalPlatform(p.slug)),
  }.toList()..sort();
  bool get folders => section == 0 && platform == null;
  EclosiaEntry? get selected => folders || entries.isEmpty
      ? null
      : entries[focus.clamp(0, entries.length - 1)];
  int get count => folders ? platforms.length : entries.length;
  String get target =>
      '$_session/${romm.idEpoch}/${selected?.key ?? (folders && platforms.isNotEmpty ? platforms[focus.clamp(0, platforms.length - 1)] : '')}';
  List<String> get actions => selected == null
      ? []
      : [
          selected!.installed ? 'play' : 'download',
          if (selected!.remote != null) 'link',
          if (selected!.shortcutKey != null ||
              selected!.nativeBuild ||
              (selected!.remote != null && selected!.local != null))
            'delete',
          'close',
        ];

  Future<void> initialize() async {
    EclosiaActionState.instance.addListener(_receiveAction);
    _prefs = await SharedPreferences.getInstance();
    if (Platform.isAndroid &&
        _prefs!.getBool('eclosia.displayDefaults') != true) {
      if (await config.isScreenSwapSupported()) {
        await config.updateSwapScreens(true);
      }
      await _prefs!.setBool('eclosia.displayDefaults', true);
    }
    rows = (_prefs!.getInt('eclosia.rows') ?? 3).clamp(2, 6);
    buildFolder = _prefs!.getString('eclosia.buildFolder') ?? '';
    background = _prefs!.getString('eclosia.background');
    romm.addListener(_connectionChanged);
    await refresh();
  }

  void _readLinks() {
    if (_account != account || _epoch != romm.idEpoch) {
      _remoteArt.clear();
      _summaries.clear();
    }
    _account = account;
    _epoch = romm.idEpoch;
    final json = jsonDecode(
      _prefs?.getString('eclosia.links.$_account') ?? '{}',
    ) as Map<String, dynamic>;
    _links = json.map((key, value) => MapEntry(key, (value as num).toInt()));
  }

  void _connectionChanged() {
    if (_disposed) return;
    if (account != _account ||
        _epoch != romm.idEpoch ||
        romm.isConnected != _wasConnected) {
      _wasConnected = romm.isConnected;
      unawaited(refresh());
    }
  }

  Future<void> refresh() async {
    final generation = ++_generation;
    loading = true;
    error = null;
    _readLinks();
    _wasConnected = romm.isConnected;
    _changed();
    try {
      final games = await repository.localGames(
        config.visibleDetectedSystems,
        images,
        buildFolder,
      );
      if (_disposed || generation != _generation) return;
      local = games;
      if (romm.isConnected) await romm.loadPlatforms();
      if (_disposed || generation != _generation) return;
      remote = [];
      await _fetchPage(generation, reset: true);
      if (_disposed || generation != _generation) return;
      _rebuild();
    } catch (e) {
      if (!_disposed && generation == _generation) error = e.toString();
    } finally {
      if (!_disposed && generation == _generation) {
        loading = false;
        _changed();
      }
    }
  }

  Future<void> _fetchPage(int generation, {bool reset = false}) async {
    hasMore = false;
    if (!romm.isConnected || folders || section == 2) return;
    final ids = platform == null
        ? <int>[]
        : romm.platforms
              .where((p) => canonicalPlatform(p.slug) == platform)
              .map((p) => p.id)
              .toList();
    if (platform != null && ids.isEmpty) return;
    final page = await romm.service.getRomsPage(
      platformIds: ids,
      limit: 100,
      offset: reset ? 0 : remote.length,
    );
    if (_disposed || generation != _generation) return;
    final known = {for (final rom in remote) rom.id: rom};
    for (final rom in page.items) {
      known[rom.id] = rom;
    }
    remote = known.values.toList();
    hasMore = page.items.isNotEmpty && remote.length < page.total;
  }

  Future<void> more() async {
    if (!hasMore || loading) return;
    loading = true;
    _changed();
    final generation = _generation;
    try {
      await _fetchPage(generation);
      if (generation == _generation) _rebuild();
    } catch (e) {
      error = e.toString();
    } finally {
      if (!_disposed && generation == _generation) {
        loading = false;
        _changed();
      }
    }
  }

  void _rebuild() {
    final key = selected?.key;
    entries = mergeLibrary(
      local
          .where(
            (entry) =>
                (platform == null || entry.platform == platform) &&
                (section != 2 ||
                    entry.platform == 'android' ||
                    entry.shortcutKey != null),
          )
          .toList(),
      remote,
      _links,
    );
    final index = entries.indexWhere((entry) => entry.key == key);
    focus = index >= 0 ? index : focus.clamp(0, (count - 1).clamp(0, 1 << 30));
    if (selected == null) detail = false;
    actionFocus = actionFocus.clamp(0, (actions.length - 1).clamp(0, 10));
  }

  void select(int index) {
    if (count == 0) return;
    focus = index.clamp(0, count - 1);
    actionFocus = actionFocus.clamp(0, (actions.length - 1).clamp(0, 10));
    _changed();
    _artDelay?.cancel();
    final entry = selected;
    final requestTarget = target;
    if (entry != null) {
      _artDelay = Timer(
        const Duration(milliseconds: 250),
        () => unawaited(_loadSceneArt(entry, requestTarget)),
      );
    }
    if (!folders && focus >= entries.length - rows * 2) unawaited(more());
  }

  void move(int delta) {
    if (detail) {
      actionFocus = (actionFocus + delta.sign).clamp(
        0,
        (actions.length - 1).clamp(0, 10),
      );
      _changed();
    } else if (count > 0) {
      select((focus + delta).clamp(0, count - 1));
    }
  }

  Future<void> open() async {
    if (folders && platforms.isNotEmpty) {
      platform = platforms[focus.clamp(0, platforms.length - 1)];
      _parentPlatform = platform;
      focus = 0;
      await refresh();
    } else if (selected != null) {
      detail = true;
      actionFocus = 0;
      _changed();
      unawaited(_loadSceneArt(selected!, target));
    }
  }

  Future<void> _loadSceneArt(EclosiaEntry entry, String requestTarget) async {
    if (entry.remote == null ||
        !romm.isConnected ||
        _remoteArt.containsKey(entry.key)) {
      return;
    }
    try {
      final data = await romm.service.getRomDetail(entry.remote!.id);
      if (_disposed || data == null || requestTarget != target) return;
      final ss = (data['ss_metadata'] as Map?)?.cast<String, dynamic>() ?? {};
      final result = <String, String>{};
      for (final (slot, value) in [
        ('hero', ss['fanart_path']),
        ('logo', ss['logo_path']),
      ]) {
        if (value == null || value.toString().isEmpty) continue;
        final path = value.toString();
        final bytes = await romm.service.fetchImageBytes(
          path.startsWith('http') || path.startsWith('/')
              ? path
              : '/assets/romm/resources/$path',
          quiet: true,
        );
        if (_disposed || requestTarget != target) return;
        if (bytes != null) {
          result[slot] = await _art.save('$account/${entry.key}', slot, bytes);
        }
      }
      if (_disposed || requestTarget != target) return;
      _remoteArt[entry.key] = result;
      final metadata = data['metadatum'] as Map?;
      if (metadata?['summary'] case final String summary) {
        _summaries[entry.key] = summary;
      }
      _changed();
    } catch (_) {}
  }

  String? _image(EclosiaEntry? entry, String slot, String? fallback) =>
      entry == null
      ? fallback
      : _prefs?.getString('eclosia.art.$account.${entry.key}.$slot') ??
            _remoteArt[entry.key]?[slot] ??
            fallback;

  String? iconFor(EclosiaEntry entry) => _image(entry, 'icon', entry.icon);

  Future<void> importImage(String slot, String path) async {
    final entry = selected;
    if (entry == null || !['icon', 'hero', 'logo'].contains(slot)) return;
    final image = await _art.import('$account/${entry.key}', slot, path);
    await _prefs?.setString('eclosia.art.$account.${entry.key}.$slot', image);
    _changed();
  }

  Future<void> changeSection(int delta) async {
    section = (section + delta).modulo(3);
    platform = null;
    focus = 0;
    detail = false;
    await refresh();
  }

  bool back() {
    if (detail) {
      detail = false;
      _changed();
      return true;
    }
    if (platform != null || section != 0) {
      platform = null;
      section = 0;
      remote = [];
      focus = platforms
          .indexOf(_parentPlatform ?? '')
          .clamp(0, (platforms.length - 1).clamp(0, 1 << 30));
      _rebuild();
      _changed();
      return true;
    }
    return false;
  }

  Future<void> setRows(int value) async {
    rows = value.clamp(2, 6);
    await _prefs?.setInt('eclosia.rows', rows);
    _changed();
  }

  Future<void> setBuildFolder(String path) async {
    buildFolder = path;
    await _prefs?.setString('eclosia.buildFolder', path);
    await refresh();
  }

  Future<void> setBackground(String path) async {
    background = await _art.import('background', 'image', path);
    await _prefs?.setString('eclosia.background', background!);
    _changed();
  }

  Future<void> linkBuild(EclosiaEntry build) async {
    final rom = selected?.remote;
    if (rom == null ||
        (!build.nativeBuild && build.shortcutKey == null) ||
        build.platform != selected!.platform) {
      return;
    }
    _links[build.key] = rom.id;
    await _prefs?.setString('eclosia.links.$account', jsonEncode(_links));
    _rebuild();
    focus = entries
        .indexWhere((entry) => entry.remote?.id == rom.id)
        .clamp(0, entries.length - 1);
    _changed();
  }

  Future<void> perform(String action) async {
    final entry = selected;
    if (busy || entry == null) return;
    if (action == 'close') {
      back();
      return;
    }
    if (!actions.contains(action)) return;
    busy = true;
    error = null;
    _changed();
    try {
      switch (action) {
        case 'link':
          await chooseLink();
        case 'play':
          if (entry.shortcutKey != null) {
            await EclosiaIntegrations.launchShortcut(entry.shortcutKey!);
          } else {
            await launch(entry);
          }
        case 'download':
          if (entry.remote == null) break;
          final download = await romm.downloadRom(
            entry.remote!,
            romFolders: config.config.romFolders,
            fileProvider: images,
            epoch: romm.idEpoch,
          );
          if (download.status != RommDownloadStatus.completed) {
            throw StateError(download.error.name);
          }
          await romm.onDownloadsSettled?.call(romm.downloadedSystems);
          await refresh();
        case 'delete':
          if (!await confirmDelete(entry)) break;
          if (entry.shortcutKey != null) {
            await EclosiaIntegrations.removeShortcut(entry.shortcutKey!);
          } else if (entry.nativeBuild && entry.local?.romPath != null) {
            await EclosiaIntegrations.deleteBuild(entry.local!.romPath!);
          } else if (entry.remote != null && entry.local != null) {
            await repository.removeRomCopy(entry);
            await romm.forgetLocalDownload(
              romname: entry.local!.romname,
              systemFolder: entry.system!.folderName,
            );
          }
          await refresh();
      }
    } catch (e) {
      error = e.toString();
    } finally {
      busy = false;
      if (!_disposed) _changed();
    }
  }

  void _receiveAction() {
    final action = EclosiaActionState.instance.value;
    if (action == null ||
        action['target'] != target ||
        action['nonce'] == _lastNonce) {
      return;
    }
    _lastNonce = action['nonce'] as int?;
    unawaited(perform(action['action'] as String));
  }

  void _changed() {
    if (_disposed) return;
    final entry = selected;
    final folder = folders && platforms.isNotEmpty
        ? platforms[focus.clamp(0, platforms.length - 1)]
        : platform;
    EclosiaSceneState.instance.setState({
      'target': target,
      'title': entry?.title ?? folder ?? 'Eclosia',
      'platform': entry?.platform ?? folder,
      'hero': _image(entry, 'hero', entry?.hero),
      'background': background,
      'logo': _image(entry, 'logo', entry?.logo),
      'icon': _image(entry, 'icon', entry?.icon),
      'description':
          _summaries[entry?.key] ??
          entry?.local?.descriptions?.values.whereType<String>().firstOrNull,
      'detail': detail,
      'installed': entry?.installed ?? false,
      'game': entry != null,
      'native': entry?.nativeBuild ?? false,
      'actions': actions,
      'actionFocus': actionFocus,
      'busy': busy,
      'error': error,
    });
    notifyListeners();
  }

  @override
  void dispose() {
    EclosiaSceneState.instance.setState({
      'title': 'Eclosia',
      'detail': false,
      'background': background,
    });
    _disposed = true;
    _artDelay?.cancel();
    _generation++;
    romm.removeListener(_connectionChanged);
    EclosiaActionState.instance.removeListener(_receiveAction);
    super.dispose();
  }
}

extension on int {
  int modulo(int divisor) => ((this % divisor) + divisor) % divisor;
}
