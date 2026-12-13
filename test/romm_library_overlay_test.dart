import 'dart:async';
import 'dart:io';

import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:neostation/models/game_model.dart';
import 'package:neostation/models/romm_library_game.dart';
import 'package:neostation/models/romm_platform.dart';
import 'package:neostation/models/romm_rom.dart';
import 'package:neostation/models/romm_rom_page.dart';
import 'package:neostation/models/system_model.dart';
import 'package:neostation/providers/romm_library_provider.dart';
import 'package:neostation/providers/romm_provider.dart';
import 'package:neostation/services/romm_service.dart';
import 'package:neostation/eclosia/library_entry.dart';

class _Server extends RommService {
  Future<RommRomPage> Function(int) page;
  final List<int> offsets = [];
  _Server(this.page);
  @override
  Future<RommRomPage> getRomsPage({
    List<int> platformIds = const [],
    int? collectionId,
    String? virtualCollectionId,
    String? search,
    List<String> genres = const [],
    List<String> companies = const [],
    int limit = 50,
    int offset = 0,
  }) {
    offsets.add(offset);
    return page(offset);
  }
}

class _Account extends RommProvider {
  final _Server server;
  final String platform;
  bool connected = true;
  String account = 'https://one.invalid';
  int epoch = 1;
  int forgotten = 0;
  _Account(this.server, {this.platform = 'nes'});
  @override
  bool get isConnected => connected;
  @override
  String get serverUrl => account;
  @override
  String get username => 'tester';
  @override
  int get idEpoch => epoch;
  @override
  RommService get service => server;
  @override
  List<RommPlatform> get platforms => [
    RommPlatform(id: 1, name: platform, slug: platform, romCount: 2),
  ];
  @override
  Future<void> loadPlatforms({bool force = false}) async {}
  @override
  Future<void> forgetLocalDownload({
    required String romname,
    required String systemFolder,
  }) async {
    forgotten++;
  }
}

RommRom _rom(int id, {String platform = 'nes'}) => RommRom(
  id: id,
  name: 'Game $id',
  platformId: 1,
  platformSlug: platform,
  fsName: 'Game$id.nes',
  fsNameNoExt: 'Game$id',
  fsExtension: 'nes',
);
SystemModel _system(String platform) => SystemModel(
  folderName: platform,
  realName: platform,
  iconImage: '',
  color: '#ffffff',
);
GameModel _local(String path) => GameModel(
  romname: path.split(RegExp(r'[/\\]')).last,
  name: 'Local',
  realname: 'Local',
  year: '',
  developer: '',
  publisher: '',
  genre: '',
  players: '',
  rating: 0,
  romPath: path,
);

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  setUp(() => SharedPreferences.setMockInitialValues({}));

  test('remote-only known platforms join the native catalogue without duplicate cards', () {
    final nes = _system('nes');
    final local = [nes];
    final available = [nes, _system('switch')];
    expect(identical(mergeLibrarySystems(local, available, {}), local), isTrue);
    final merged = mergeLibrarySystems(local, available, {
      'nes': 10,
      'switch': 3,
      'unknown': 1,
    });
    expect(merged.map((s) => s.folderName), ['nes', 'switch']);
    expect(identical(merged.first, nes), isTrue);
    expect(merged.last.romCount, 3);
    expect(available.last.detected, isFalse);
  });

  test('normal NeoStation list keeps installed identity and adds uninstalled remote rows', () async {
    final server = _Server(
      (_) async => RommRomPage(items: [_rom(1), _rom(2)], total: 2),
    );
    final account = _Account(server);
    final library = RommLibraryProvider(
      account,
      _system('nes'),
      localExists: (_) async => true,
    );
    addTearDown(library.dispose);
    addTearDown(account.dispose);
    final local = _local('/roms/nes/Game1.nes');
    final result = await library.merge([local]);
    expect(result, hasLength(2));
    expect(result.contains(local), isTrue);
    expect(result.whereType<RommLibraryGame>().single.name, 'Game 2');
    expect(library.entryFor(local)!.remote!.id, 1);
    expect(
      library.entryFor(result.whereType<RommLibraryGame>().single)!.installed,
      isFalse,
    );
    account.connected = false;
    expect(await library.merge([local]), [local]);
    expect(library.entries, isEmpty);
  });

  test('pagination appends without duplicating the first page', () async {
    final server = _Server(
      (offset) async => RommRomPage(items: [_rom(offset + 1)], total: 2),
    );
    final account = _Account(server);
    final library = RommLibraryProvider(account, _system('nes'));
    addTearDown(library.dispose);
    addTearDown(account.dispose);
    expect(await library.merge([]), hasLength(1));
    expect(library.hasMore, isTrue);
    await library.fetchMore();
    expect(await library.merge([]), hasLength(2));
    expect(server.offsets, [0, 1]);
    expect(library.hasMore, isFalse);
  });

  test('an old account page cannot appear after switching accounts', () async {
    final held = Completer<RommRomPage>();
    final started = Completer<void>();
    final server = _Server((_) {
      started.complete();
      return held.future;
    });
    final account = _Account(server);
    final library = RommLibraryProvider(account, _system('nes'));
    addTearDown(library.dispose);
    addTearDown(account.dispose);
    final pending = library.merge([]);
    await started.future;
    account.account = 'https://two.invalid';
    account.epoch++;
    held.complete(RommRomPage(items: [_rom(1)], total: 1));
    expect(await pending, isEmpty);
    server.page = (_) async => RommRomPage(items: [_rom(2)], total: 1);
    expect((await library.merge([])).single.name, 'Game 2');
  });

  test('a manually associated nup replaces the remote placeholder', () async {
    final server = _Server(
      (_) async => RommRomPage(items: [_rom(1, platform: 'switch')], total: 1),
    );
    final account = _Account(server, platform: 'switch');
    final library = RommLibraryProvider(
      account,
      _system('switch'),
      localExists: (_) async => true,
    );
    addTearDown(library.dispose);
    addTearDown(account.dispose);
    final build = _local('/roms/switch/Unknown.nup');
    final initial = await library.merge([build]);
    expect(initial, hasLength(2));
    await library.linkBuild(
      library.entryFor(initial.whereType<RommLibraryGame>().single)!,
      library.entryFor(build)!,
    );
    expect(await library.merge([build]), [build]);
    expect(library.entryFor(build)!.nativeBuild, isTrue);
  });

  test(
    'deleting a linked local copy leaves saves and a downloadable remote row',
    () async {
      final dir = await Directory.systemTemp.createTemp('eclosia-romm-delete-');
      addTearDown(() => dir.delete(recursive: true));
      final romFile = await File('${dir.path}/Game1.nes').writeAsString('rom');
      final save = await File('${dir.path}/Game1.sav')
          .writeAsString('keep save');
      final server = _Server(
        (_) async => RommRomPage(items: [_rom(1)], total: 1),
      );
      final account = _Account(server);
      final library = RommLibraryProvider(account, _system('nes'));
      addTearDown(library.dispose);
      addTearDown(account.dispose);
      final game = _local(romFile.path);
      var revisions = 0;
      library.addListener(() => revisions++);
      await library.merge([game]);
      await library.remove(library.entryFor(game)!);
      expect(await romFile.exists(), isFalse);
      expect(await save.readAsString(), 'keep save');
      expect(account.forgotten, 1);
      final next = await library.merge([game]);
      expect(next.single, isA<RommLibraryGame>());
      expect(library.entryFor(next.single)!.installed, isFalse);
      expect(
        revisions,
        greaterThan(1),
        reason: 'The open action page must repaint after removal',
      );
      final reopened = RommLibraryProvider(account, _system('nes'));
      addTearDown(reopened.dispose);
      final afterReopening = await reopened.merge([game]);
      expect(afterReopening.single, isA<RommLibraryGame>());
      expect(reopened.entryFor(afterReopening.single)!.installed, isFalse);
    },
  );
}
