import 'package:flutter/material.dart';
import 'package:flutter_screenutil/flutter_screenutil.dart';

import '../utils/gamepad_nav.dart';
import '../services/gamepad/gamepad_navigation_manager.dart';
import 'visuals.dart';

class EclosiaChoiceDialog extends StatefulWidget {
  final String title;
  final List<String> choices;
  const EclosiaChoiceDialog({
    super.key,
    required this.title,
    required this.choices,
  });
  static Future<int?> show(
    BuildContext context,
    String title,
    List<String> choices,
  ) => showDialog<int>(
    context: context,
    builder: (_) => EclosiaChoiceDialog(title: title, choices: choices),
  );
  @override
  State<EclosiaChoiceDialog> createState() => _EclosiaChoiceDialogState();
}

class _EclosiaChoiceDialogState extends State<EclosiaChoiceDialog> {
  late final GamepadNavigation _nav;
  final _scroll = ScrollController();
  int _focus = 0;
  late final String _layer = 'eclosia-choice-${identityHashCode(this)}';
  @override
  void initState() {
    super.initState();
    _nav = GamepadNavigation(
      onNavigateUp: () => _move(-1),
      onNavigateDown: () => _move(1),
      onSelectItem: () {
        if (widget.choices.isNotEmpty) Navigator.pop(context, _focus);
      },
      onBack: () => Navigator.pop(context),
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

  void _move(int delta) {
    if (widget.choices.isEmpty) return;
    setState(
      () => _focus = (_focus + delta).clamp(0, widget.choices.length - 1),
    );
    if (_scroll.hasClients) {
      _scroll.animateTo(
        (_focus * 44.h).clamp(0, _scroll.position.maxScrollExtent),
        duration: const Duration(milliseconds: 150),
        curve: Curves.easeOut,
      );
    }
  }

  @override
  void dispose() {
    GamepadNavigationManager.popLayer(_layer);
    _nav.dispose();
    _scroll.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => AlertDialog(
    backgroundColor: EclosiaStyle.surface,
    shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20.r)),
    title: Text(widget.title, style: const TextStyle(color: EclosiaStyle.ink)),
    content: SizedBox(
      width: 350.w,
      height: 280.h,
      child: ListView.builder(
        controller: _scroll,
        itemCount: widget.choices.length,
        itemExtent: 44.h,
        itemBuilder: (_, index) => InkWell(
          onTap: () => Navigator.pop(context, index),
          child: Container(
            padding: EdgeInsets.symmetric(horizontal: 12.w),
            alignment: Alignment.centerLeft,
            decoration: BoxDecoration(
              color: _focus == index
                  ? EclosiaStyle.focus.withValues(alpha: 0.2)
                  : Colors.transparent,
              borderRadius: BorderRadius.circular(10.r),
            ),
            child: Text(
              widget.choices[index],
              style: TextStyle(color: EclosiaStyle.ink, fontSize: 14.sp),
            ),
          ),
        ),
      ),
    ),
  );
}
