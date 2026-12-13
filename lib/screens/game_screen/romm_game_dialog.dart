import 'package:flutter/material.dart';
import 'package:flutter_localization/flutter_localization.dart';
import 'package:flutter_screenutil/flutter_screenutil.dart';

import '../../eclosia/choice_dialog.dart';
import '../../eclosia/library_entry.dart';
import '../../l10n/app_locale.dart';
import '../../models/game_model.dart';
import '../../providers/file_provider.dart';
import '../../providers/romm_library_provider.dart';
import '../../providers/sqlite_config_provider.dart';
import '../../utils/gamepad_nav.dart';
import '../../services/gamepad/gamepad_navigation_manager.dart';
import '../../widgets/confirm_action_dialog.dart';

/// A normal NeoStation modal between selection and a local/remote operation.
class RommGameDialog extends StatefulWidget {
  final EclosiaEntry entry;
  final RommLibraryProvider library;
  final SqliteConfigProvider config;
  final FileProvider images;
  final Future<void> Function() reload;
  const RommGameDialog({
    super.key,
    required this.entry,
    required this.library,
    required this.config,
    required this.images,
    required this.reload,
  });
  static Future<GameModel?> show(
    BuildContext context, {
    required EclosiaEntry entry,
    required RommLibraryProvider library,
    required SqliteConfigProvider config,
    required FileProvider images,
    required Future<void> Function() reload,
  }) => showDialog<GameModel>(
    context: context,
    builder: (_) => RommGameDialog(
      entry: entry,
      library: library,
      config: config,
      images: images,
      reload: reload,
    ),
  );
  @override
  State<RommGameDialog> createState() => _RommGameDialogState();
}

class _RommGameDialogState extends State<RommGameDialog> {
  late final GamepadNavigation _nav;
  late final String _scope = widget.library.scope;
  late final int _epoch = widget.library.romm.idEpoch;
  late final String _layer = 'romm-game-${identityHashCode(this)}';
  bool _busy = false;
  String? _error;
  int _focus = 0;
  EclosiaEntry get entry =>
      widget.library.entryForRemote(widget.entry.remote!.id) ?? widget.entry;
  bool get _current =>
      widget.library.current &&
      widget.library.scope == _scope &&
      widget.library.romm.idEpoch == _epoch;
  List<String> get _actions => [
    if (_current) entry.installed ? 'play' : 'download',
    if (_current && widget.library.builds.isNotEmpty) 'link',
    if (_current && entry.local != null) 'delete',
    'close',
  ];
  String _label(String action) => switch (action) {
    'play' => AppLocale.play.getString(context),
    'download' => AppLocale.download.getString(context),
    'delete' => AppLocale.eclosiaRemoveLocal.getString(context),
    'link' => AppLocale.eclosiaLinkBuild.getString(context),
    _ => AppLocale.close.getString(context),
  };
  @override
  void initState() {
    super.initState();
    widget.library.romm.addListener(_changed);
    widget.library.addListener(_changed);
    _nav = GamepadNavigation(
      onNavigateUp: () => _move(-1),
      onNavigateDown: () => _move(1),
      onNavigateLeft: () => _move(-1),
      onNavigateRight: () => _move(1),
      onSelectItem: () =>
          _perform(_actions[_focus.clamp(0, _actions.length - 1)]),
      onBack: () {
        if (!_busy) {
          Navigator.pop(context);
        } else {
          _cancelDownload();
        }
      },
    );
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted) return;
      _nav.initialize();
      GamepadNavigationManager.pushLayer(
        _layer,
        modal: true,
        onActivate: _nav.activate,
        onDeactivate: _nav.deactivate,
      );
    });
  }

  void _changed() {
    if (mounted) setState(() {});
  }

  void _move(int delta) {
    if (!_busy) {
      setState(() => _focus = (_focus + delta).clamp(0, _actions.length - 1));
    }
  }

  Future<void> _perform(String action) async {
    if (_busy) return;
    if (action == 'close') {
      Navigator.pop(context);
      return;
    }
    if (!_current) return;
    final selected = entry;
    if (action == 'play') {
      Navigator.pop(context, selected.local);
      return;
    }
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      if (action == 'download') {
        await widget.library.download(
          selected,
          widget.config.config.romFolders,
          widget.images,
        );
      } else if (action == 'delete') {
        final confirmed = await ConfirmActionDialog.show(
          context,
          title: AppLocale.eclosiaRemoveLocal.getString(context),
          body: AppLocale.eclosiaDeleteWarning.getString(context),
          confirmLabel: AppLocale.delete.getString(context),
          icon: Icons.delete_outline,
        );
        if (!confirmed || !_current) return;
        await widget.library.remove(selected);
      } else if (action == 'link') {
        final builds = widget.library.builds;
        final index = await EclosiaChoiceDialog.show(
          context,
          _label('link'),
          builds.map((e) => e.title).toList(),
        );
        if (index == null || !_current) return;
        await widget.library.linkBuild(selected, builds[index]);
      }
      if (_current) await widget.reload();
    } catch (e) {
      if (mounted) _error = e.toString();
    } finally {
      if (mounted) {
        setState(() {
          _busy = false;
          _focus = 0;
        });
      }
    }
  }

  void _cancelDownload() {
    if (_current) widget.library.romm.cancelDownload(widget.entry.remote!.id);
  }

  @override
  void dispose() {
    widget.library.romm.removeListener(_changed);
    widget.library.removeListener(_changed);
    GamepadNavigationManager.popLayer(_layer);
    _nav.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => PopScope(
    canPop: !_busy,
    child: AlertDialog(
      title: Text(entry.title),
      content: SizedBox(
        width: 350.w,
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            if (_busy)
              Padding(
                padding: EdgeInsets.all(12.r),
                child: LinearProgressIndicator(
                  value: widget.library.romm
                      .downloadFor(widget.entry.remote!.id)
                      ?.fraction,
                ),
              ),
            if (_error != null)
              Text(
                _error!,
                style: TextStyle(color: Theme.of(context).colorScheme.error),
              ),
            if (_busy)
              TextButton(
                onPressed: _cancelDownload,
                child: Text(AppLocale.cancel.getString(context)),
              ),
            for (var i = 0; i < _actions.length; i++)
              Padding(
                padding: EdgeInsets.symmetric(vertical: 3.h),
                child: SizedBox(
                  width: double.infinity,
                  child: i == _focus
                      ? FilledButton(
                          onPressed: _busy ? null : () => _perform(_actions[i]),
                          child: Text(_label(_actions[i])),
                        )
                      : TextButton(
                          onPressed: _busy ? null : () => _perform(_actions[i]),
                          child: Text(_label(_actions[i])),
                        ),
                ),
              ),
          ],
        ),
      ),
    ),
  );
}
