import 'dart:io';

import 'package:path/path.dart' as p;

import '../models/game_model.dart';
import '../models/system_model.dart';
import '../providers/file_provider.dart';
import '../repositories/game_repository.dart';
import '../services/saf_directory_service.dart';
import '../constants/system_folder_names.dart';
import 'integrations.dart';
import 'library_entry.dart';

class EclosiaLibraryRepository {
  Future<List<EclosiaEntry>> localGames(
    List<SystemModel> systems,
    FileProvider images,
    String buildFolder,
  ) async {
    final database = await GameRepository.loadDatabase();
    final result = <EclosiaEntry>[];
    for (final system in systems) {
      for (final row in database[system.folderName] ?? []) {
        if (row.isHidden) continue;
        final game = GameModel.fromDatabaseModel(row);
        final platform = canonicalPlatform(system.folderName);
        final extension = p
            .extension(Uri.decodeComponent(row.romPath))
            .toLowerCase();
        if (Platform.isAndroid &&
            !SystemFolderNames.isAndroidApps(system.folderName) &&
            !await EclosiaIntegrations.buildExists(row.romPath)) {
          continue;
        }
        String? titleId = platform == 'switch'
            ? nativeTitleId(game.titleId)
            : null;
        if (titleId == null &&
            platform == 'switch' &&
            extension == '.nutshell') {
          try {
            titleId = frontendTitleId(
              await GameRepository.readLaunchDescriptor(row.romPath),
            );
          } catch (_) {}
        }
        String? art(String kind) {
          final path = game.getImagePath(system.folderName, kind, images);
          return File(path).existsSync() ? path : null;
        }

        result.add(
          EclosiaEntry(
            key: 'local:${row.romPath}',
            title: row.displayTitle,
            platform: platform,
            local: game,
            system: system,
            titleId: titleId,
            icon: art('box2d'),
            hero: art('fanarts'),
            logo: art('wheels'),
            nativeBuild: extension == '.nup' || extension == '.nutshell',
          ),
        );
      }
    }
    if (buildFolder.isNotEmpty && Directory(buildFolder).existsSync()) {
      final switchSystems = systems.where(
        (s) => canonicalPlatform(s.folderName) == 'switch',
      );
      if (switchSystems.isNotEmpty) {
        await for (final file in Directory(
          buildFolder,
        ).list(recursive: true, followLinks: false)) {
          if (file is! File ||
              ![
                '.nup',
                '.nutshell',
              ].contains(p.extension(file.path).toLowerCase())) {
            continue;
          }
          if (result.any((entry) => entry.local?.romPath == file.path)) {
            continue;
          }
          String? titleId;
          if (p.extension(file.path).toLowerCase() == '.nutshell' &&
              await file.length() <= 512) {
            try {
              titleId = frontendTitleId(await file.readAsString());
            } catch (_) {}
          }
          final name = p.basename(file.path);
          result.add(
            EclosiaEntry(
              key: 'local:${file.path}',
              title: p.basenameWithoutExtension(file.path),
              platform: 'switch',
              system: switchSystems.first,
              titleId: titleId,
              nativeBuild: true,
              local: GameModel(
                romname: name,
                realname: name,
                name: name,
                year: '',
                developer: '',
                publisher: '',
                genre: '',
                players: '',
                rating: 0,
                romPath: file.path,
                systemFolderName: 'switch',
              ),
            ),
          );
        }
      }
    }
    if (Platform.isAndroid) {
      for (final shortcut in await EclosiaIntegrations.shortcuts()) {
        final native = shortcut['package'] == 'dev.nxnative.android.peanuts';
        final id = native
            ? nativeTitleId(
                (shortcut['id'] as String).replaceFirst(RegExp('^game-'), ''),
              )
            : null;
        if (id != null && result.any((entry) => entry.titleId == id)) continue;
        result.add(
          EclosiaEntry(
            key: 'shortcut:${shortcut['key']}',
            title: shortcut['title'] as String,
            platform: native
                ? 'switch'
                : (shortcut['package'] as String).startsWith('cyou.joiplay.')
                ? 'rpgmaker'
                : 'android',
            shortcutKey: shortcut['key'] as String,
            icon: shortcut['icon'] as String?,
            titleId: id,
          ),
        );
      }
    }
    return result;
  }

  Future<void> removeRomCopy(EclosiaEntry entry) async {
    final path = entry.local?.romPath;
    if (entry.remote == null || path == null || entry.system == null) {
      throw StateError('No local ROM');
    }
    final extension = p.extension(Uri.decodeComponent(path)).toLowerCase();
    if (['.sav', '.srm', '.state', '.bak'].contains(extension)) {
      throw StateError('Not a ROM');
    }
    if (await GameRepository.isLaunchDirectory(path)) {
      throw StateError(
        'Directory games must be managed from their system settings',
      );
    }
    if (path.startsWith('content://')) {
      if (!await SafDirectoryService.deleteFile(path)) {
        throw StateError('Local ROM deletion failed');
      }
    } else {
      final file = File(
        path.startsWith('file://') ? Uri.parse(path).toFilePath() : path,
      );
      if (!await file.exists()) return;
      await file.delete();
    }
  }
}
