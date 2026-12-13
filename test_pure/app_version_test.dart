import 'dart:io';

import 'package:neostation/app_version.dart';
import 'package:neostation/utils/version_compare.dart';
import 'package:test/test.dart';

/// The update check reads [appVersion], not the platform's version string
/// (macOS keeps only numbers, so a release candidate would read as the
/// release). It has to say what pubspec.yaml says.
void main() {
  test('appVersion matches the version in pubspec.yaml', () {
    final line = File('pubspec.yaml')
        .readAsLinesSync()
        .firstWhere((line) => line.startsWith('version:'));
    final pubspecVersion = line.substring('version:'.length).trim();

    expect(
      appVersion,
      pubspecVersion.split('+').first,
      reason: 'Update lib/app_version.dart together with pubspec.yaml',
    );
    expect(parseSemVersion(appVersion), isNotNull);
    expect(
      parseSemVersion(appVersion)!.compareTo(parseSemVersion(appVersionLabel)!),
      0,
      reason: 'Installed updater version and release label must agree',
    );
  });
  test(
    'delivery updates the published Argosy APK without a version downgrade',
    () {
      final properties = Map.fromEntries(
        File('version.properties')
            .readAsLinesSync()
            .where((line) => line.contains('='))
            .map((line) {
              final separator = line.indexOf('=');
              return MapEntry(
                line.substring(0, separator),
                line.substring(separator + 1),
              );
            }),
      );
      final build = int.parse(properties['build']!);
      final code = int.parse(properties['androidVersionCodeOffset']!) + build;
      final version = File('pubspec.yaml')
          .readAsLinesSync()
          .firstWhere((line) => line.startsWith('version:'))
          .substring(8)
          .trim();
      expect(
        code,
        greaterThan(3000008),
        reason: 'Actual versionCode of the published a08 APK',
      );
      expect(int.parse(version.split('+').last), code);
      expect(
        appVersionLabel,
        'a${properties['base']}-${build.toString().padLeft(2, '0')}',
      );
    },
  );
}
