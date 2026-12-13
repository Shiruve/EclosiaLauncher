import 'dart:async';

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../eclosia/library_entry.dart';
import '../providers/sqlite_config_provider.dart';
import '../providers/romm_provider.dart';

/// Keeps remote-only platforms in the normal NeoStation systems catalogue.
class RommSystemsBinding extends StatefulWidget {
  final Widget child;
  const RommSystemsBinding({super.key, required this.child});
  @override
  State<RommSystemsBinding> createState() => _RommSystemsBindingState();
}

class _RommSystemsBindingState extends State<RommSystemsBinding> {
  RommProvider? _romm;
  SqliteConfigProvider? _config;
  bool _queued = false;
  bool _disposed = false;
  String _loadedScope = '';
  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    if (_config != null) return;
    _config = context.read<SqliteConfigProvider>();
    _romm = context.read<RommProvider?>();
    _romm?.addListener(_schedule);
    _schedule();
    unawaited(_restoreNeoLayout());
  }

  Future<void> _restoreNeoLayout() async {
    final prefs = await SharedPreferences.getInstance();
    if (_disposed) return;
    if (prefs.getBool('eclosia.displayDefaults') == true &&
        prefs.getBool('eclosia.neoLayout') != true) {
      await _config!.updateSwapScreens(false);
      await prefs.setBool('eclosia.neoLayout', true);
    }
  }

  void _schedule() {
    if (_queued || _disposed) return;
    _queued = true;
    scheduleMicrotask(() async {
      _queued = false;
      if (_disposed) return;
      final romm = _romm;
      final platforms = <String, int>{};
      if (romm != null && romm.isConnected) {
        final scope = '${romm.serverUrl}|${romm.username}|${romm.idEpoch}';
        if (_loadedScope != scope) {
          _loadedScope = scope;
          await romm.loadPlatforms();
          if (_disposed) return;
        }
        if (romm.isConnected) {
          for (final p in romm.platforms) {
            platforms[canonicalPlatform(p.slug)] = p.romCount;
            if (p.fsSlug != null) {
              platforms[canonicalPlatform(p.fsSlug!)] = p.romCount;
            }
          }
        }
      } else {
        _loadedScope = '';
      }
      _config!.setRemoteLibraryPlatforms(platforms);
    });
  }

  @override
  void dispose() {
    _disposed = true;
    _romm?.removeListener(_schedule);
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => widget.child;
}
