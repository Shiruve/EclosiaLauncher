import 'package:flutter/services.dart';

class EclosiaIntegrations {
  static const _channel = MethodChannel('fr.eclosia.launcher/integrations');

  static Future<List<Map<String, dynamic>>> shortcuts() async {
    final rows = await _channel.invokeListMethod<dynamic>('shortcuts') ?? [];
    return rows.map((row) => Map<String, dynamic>.from(row as Map)).toList();
  }

  static Future<void> launchShortcut(String key) =>
      _channel.invokeMethod('launchShortcut', {'key': key});
  static Future<void> removeShortcut(String key) =>
      _channel.invokeMethod('removeShortcut', {'key': key});
  static Future<void> deleteBuild(String path) =>
      _channel.invokeMethod('deleteBuild', {'path': path});
  static Future<bool> buildExists(String path) async =>
      await _channel.invokeMethod<bool>('buildExists', {'path': path}) ?? false;
}
