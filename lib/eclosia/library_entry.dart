import '../models/game_model.dart';
import '../models/romm_rom.dart';
import '../models/system_model.dart';

String canonicalPlatform(String value) => switch (value.toLowerCase()) {
  'nintendoswitch' || 'nswitch' => 'switch',
  '3ds' || 'n3ds' => 'n3ds',
  'gamecube' || 'ngc' => 'gc',
  'playstation' || 'ps1' => 'psx',
  'playstation3' || 'playstation-3' => 'ps3',
  'megadrive' => 'genesis',
  _ => value.toLowerCase(),
};

/// Adds only known remote-only platforms and preserves the local list identity
/// when no card needs adding, as NeoStation's view caches expect.
List<SystemModel> mergeLibrarySystems(
  List<SystemModel> local,
  List<SystemModel> available,
  Map<String, int> remoteCounts,
) {
  final folders = local.map((s) => s.folderName).toSet();
  final remote = <SystemModel>[];
  for (final system in available) {
    final count = remoteCounts[canonicalPlatform(system.folderName)] ?? 0;
    if (count > 0 && folders.add(system.folderName)) {
      remote.add(system.copyWith(detected: true, romCount: count));
    }
  }
  return remote.isEmpty ? local : [...local, ...remote];
}

String? nativeTitleId(String? raw) {
  final id = raw?.trim().toUpperCase();
  if (id == null || !RegExp(r'^01[0-9A-F]{14}$').hasMatch(id)) return null;
  return (BigInt.parse(id, radix: 16) & ~BigInt.from(0x1fff))
      .toRadixString(16)
      .padLeft(16, '0')
      .toUpperCase();
}

String? frontendTitleId(String contents) {
  if (contents.length > 512) return null;
  final lines = contents.split('\n').map((line) => line.trim()).toList();
  if (lines.length < 2 ||
      lines.first != 'Peanuts Native dev.nxnative.android.peanuts') {
    return null;
  }
  return nativeTitleId(lines[1]);
}

class EclosiaEntry {
  final String key;
  final String title;
  final String platform;
  final GameModel? local;
  final SystemModel? system;
  final RommRom? remote;
  final String? shortcutKey;
  final String? titleId;
  final String? icon;
  final String? hero;
  final String? logo;
  final bool nativeBuild;

  const EclosiaEntry({
    required this.key,
    required this.title,
    required this.platform,
    this.local,
    this.system,
    this.remote,
    this.shortcutKey,
    this.titleId,
    this.icon,
    this.hero,
    this.logo,
    this.nativeBuild = false,
  });

  bool get installed => local != null || shortcutKey != null;

  EclosiaEntry withRemote(RommRom rom) => EclosiaEntry(
    key: 'romm:${rom.id}',
    title: rom.name,
    platform: platform,
    local: local,
    system: system,
    remote: rom,
    shortcutKey: shortcutKey,
    titleId: titleId,
    icon: icon,
    hero: hero,
    logo: logo,
    nativeBuild: nativeBuild,
  );
}

List<EclosiaEntry> mergeLibrary(
  List<EclosiaEntry> local,
  List<RommRom> remote,
  Map<String, int> manualLinks,
) {
  final remaining = [...local];
  final result = <EclosiaEntry>[];
  for (final rom in remote) {
    final titleId = nativeTitleId(rom.titleId);
    final matches = remaining
        .where(
          (entry) =>
              entry.platform == canonicalPlatform(rom.platformSlug) &&
              (manualLinks[entry.key] == rom.id ||
                  (titleId != null && entry.titleId == titleId) ||
                  (!entry.nativeBuild && entry.local?.romname == rom.fsName)),
        )
        .toList();
    matches.sort(
      (a, b) => (b.nativeBuild ? 1 : 0).compareTo(a.nativeBuild ? 1 : 0),
    );
    if (matches.isNotEmpty) {
      result.add(matches.first.withRemote(rom));
      remaining.removeWhere((entry) => matches.contains(entry));
    } else {
      result.add(
        EclosiaEntry(
          key: 'romm:${rom.id}',
          title: rom.name,
          platform: canonicalPlatform(rom.platformSlug),
          remote: rom,
        ),
      );
    }
  }
  return [...result, ...remaining]
    ..sort((a, b) => a.title.toLowerCase().compareTo(b.title.toLowerCase()));
}
