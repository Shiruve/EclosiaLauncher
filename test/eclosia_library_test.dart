import 'package:flutter_test/flutter_test.dart';
import 'package:neostation/eclosia/library_entry.dart';
import 'package:neostation/models/romm_rom.dart';
import 'package:neostation/utils/version_compare.dart';

RommRom remote(int id, {String? titleId, String name = 'Remote game'}) =>
    RommRom(
      id: id,
      name: name,
      platformId: 1,
      platformSlug: 'switch',
      fsName: '$name.nsp',
      fsNameNoExt: name,
      fsExtension: 'nsp',
      titleId: titleId,
    );

void main() {
  test('native build is preferred over a ROM on the single remote card', () {
    const rom = EclosiaEntry(
      key: 'rom',
      title: 'ROM',
      platform: 'switch',
      titleId: '0100123456780000',
    );
    const build = EclosiaEntry(
      key: 'build',
      title: 'Different filename',
      platform: 'switch',
      titleId: '0100123456780000',
      nativeBuild: true,
    );
    final merged = mergeLibrary(
      [rom, build],
      [remote(2, titleId: '0100123456780000')],
      {},
    );
    expect(merged, hasLength(1));
    expect(merged.single.nativeBuild, isTrue);
    expect(merged.single.key, 'romm:2');
    expect(merged.single.remote?.id, 2);
  });
  test('unknown build identity is never guessed from display title', () {
    const build = EclosiaEntry(
      key: 'build',
      title: 'Remote game',
      platform: 'switch',
      nativeBuild: true,
    );
    expect(mergeLibrary([build], [remote(2)], {}), hasLength(2));
    expect(mergeLibrary([build], [remote(2)], {'build': 2}), hasLength(1));
  });
  test('manual links cannot attach a build across platforms', () {
    const build = EclosiaEntry(
      key: 'build',
      title: 'Game',
      platform: 'ps3',
      nativeBuild: true,
    );
    expect(mergeLibrary([build], [remote(2)], {'build': 2}), hasLength(2));
  });
  test('frontend marker is bounded and validates the package and id', () {
    expect(
      frontendTitleId(
        'Peanuts Native dev.nxnative.android.peanuts\n0100123456780800\n',
      ),
      '0100123456780000',
    );
    expect(
      frontendTitleId('Peanuts Native wrong.app\n0100123456780000\n'),
      isNull,
    );
    expect(nativeTitleId('010012345678ZZZZ'), isNull);
    expect(nativeTitleId('0400123456780000'), isNull);
    expect(frontendTitleId('x' * 513), isNull);
  });
  test('Eclosia update versions compare numerically without downgrades', () {
    expect(isNewerVersion('a0.0.1-09', 'a0.0.1-10'), isTrue);
    expect(isNewerVersion('a0.0.1-09', 'a0.0.1-08'), isFalse);
    expect(isNewerVersion('a0.0.1-09', '0.0.1-alpha.9'), isFalse);
  });
  test('remote title id survives parsing', () {
    expect(
      RommRom.fromJson({'id': 5, 'title_id': '0100123456780000'}).titleId,
      '0100123456780000',
    );
  });
}
