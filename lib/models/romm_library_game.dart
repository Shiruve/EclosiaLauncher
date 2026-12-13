import 'dart:io';

import 'game_model.dart';
import 'romm_rom.dart';
import 'system_model.dart';
import '../providers/file_provider.dart';

/// Ephemeral remote row. It is never inserted into the local ROM database.
class RommLibraryGame extends GameModel {
  final Map<String, String> artwork;
  final void Function(String) requestArtwork;
  RommLibraryGame(
    RommRom rom,
    SystemModel system,
    String identity,
    this.artwork,
    this.requestArtwork,
  ) : super(
        romname: rom.fsName,
        realname: rom.name,
        name: rom.name,
        year: '',
        developer: '',
        publisher: '',
        genre: '',
        players: '',
        rating: 0,
        romPath: identity,
        systemId: system.id,
        systemFolderName: system.folderName,
        titleId: rom.titleId,
      );

  @override
  String getImagePath(
    String systemFolderName,
    String imageType, [
    FileProvider? fileProvider,
  ]) {
    final local = super.getImagePath(systemFolderName, imageType, fileProvider);
    if (File(local).existsSync()) return local;
    if (artwork[imageType] case final String cached) return cached;
    if (['box2d', 'fanarts', 'wheels'].contains(imageType)) {
      requestArtwork(imageType);
    }
    return local;
  }
}
