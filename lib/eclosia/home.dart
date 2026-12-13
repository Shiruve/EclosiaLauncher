import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_localization/flutter_localization.dart';
import 'package:flutter_screenutil/flutter_screenutil.dart';
import 'package:file_picker/file_picker.dart';
import 'package:provider/provider.dart';

import '../l10n/app_locale.dart';
import '../providers/file_provider.dart';
import '../providers/romm_provider.dart';
import '../providers/sqlite_config_provider.dart';
import '../screens/app_screen.dart';
import '../services/game_service.dart';
import '../services/romm/romm_cover_image_provider.dart';
import '../utils/gamepad_nav.dart';
import '../widgets/confirm_action_dialog.dart';
import 'choice_dialog.dart';
import 'library_controller.dart';
import 'library_entry.dart';
import 'library_repository.dart';
import 'stage.dart';
import 'visuals.dart';

class EclosiaHome extends StatefulWidget {
  const EclosiaHome({super.key});
  @override
  State<EclosiaHome> createState() => _EclosiaHomeState();
}

class _EclosiaHomeState extends State<EclosiaHome> with WidgetsBindingObserver {
  late final EclosiaLibraryController _library;
  late final GamepadNavigation _nav;
  final _scroll = ScrollController();
  bool _ready = false;
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _library = EclosiaLibraryController(
      context.read<SqliteConfigProvider>(),
      context.read<FileProvider>(),
      context.read<RommProvider>(),
      EclosiaLibraryRepository(),
      _launch,
      _confirmDelete,
      chooseLink: _chooseLink,
    );
    _nav = GamepadNavigation(
      onNavigateUp: () => _library.move(-1),
      onNavigateDown: () => _library.move(1),
      onNavigateLeft: () => _library.move(-_library.rows),
      onNavigateRight: () => _library.move(_library.rows),
      onSelectItem: () {
        if (_library.detail && _library.actions.isNotEmpty) {
          unawaited(_library.perform(_library.actions[_library.actionFocus]));
        } else {
          unawaited(_library.open());
        }
      },
      onBack: _library.back,
      onLeftBumper: () => unawaited(_library.changeSection(-1)),
      onRightBumper: () => unawaited(_library.changeSection(1)),
      onPreviousTab: () => unawaited(_library.changeSection(-1)),
      onNextTab: () => unawaited(_library.changeSection(1)),
      onXButton: _menu,
      onSettings: () => AppNavigation.goToTab(AppTabs.settings),
    );
    _library.addListener(_changed);
    WidgetsBinding.instance.addPostFrameCallback((_) async {
      if (!mounted) return;
      AppNavigation.deactivate();
      _nav.initialize();
      GamepadNavigationManager.pushLayer(
        'eclosia-home',
        onActivate: _nav.activate,
        onDeactivate: _nav.deactivate,
      );
      await _library.initialize();
      if (mounted) setState(() => _ready = true);
    });
  }

  void _changed() {
    if (!mounted) return;
    setState(() {});
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted || !_scroll.hasClients || _library.count == 0) return;
      final viewport = _scroll.position.viewportDimension;
      final columns = (_library.count / _library.rows).ceil();
      final columnWidth =
          (_scroll.position.maxScrollExtent + viewport) / columns;
      final left = (_library.focus ~/ _library.rows) * columnWidth;
      final right = left + columnWidth;
      double? target;
      if (left < _scroll.offset) target = left;
      if (right > _scroll.offset + viewport) target = right - viewport;
      if (target != null) {
        unawaited(
          _scroll.animateTo(
            target.clamp(0, _scroll.position.maxScrollExtent),
            duration: const Duration(milliseconds: 180),
            curve: Curves.easeOut,
          ),
        );
      }
    });
  }

  Future<void> _launch(EclosiaEntry entry) async {
    if (entry.local == null || entry.system == null) return;
    final result = await GameService.launchGame(
      context,
      entry.system!,
      entry.local!,
    );
    if (!result.success) throw StateError(result.errorMessage ?? '');
  }

  Future<bool> _confirmDelete(EclosiaEntry entry) => ConfirmActionDialog.show(
    context,
    title: AppLocale.eclosiaRemoveLocal.getString(context),
    body: AppLocale.eclosiaDeleteWarning.getString(context),
    confirmLabel: AppLocale.delete.getString(context),
    icon: Icons.delete_outline,
  );

  Future<void> _chooseLink() async {
    final target = _library.target;
    final builds = _library.local
        .where(
          (entry) =>
              (entry.nativeBuild || entry.shortcutKey != null) &&
              entry.platform == _library.selected?.platform,
        )
        .toList();
    final index = await EclosiaChoiceDialog.show(
      context,
      AppLocale.eclosiaLinkBuild.getString(context),
      builds.map((entry) => entry.title).toList(),
    );
    if (index != null && mounted && target == _library.target) {
      await _library.linkBuild(builds[index]);
    }
  }

  Future<void> _menu() async {
    final labels = [
      AppLocale.refresh.getString(context),
      AppLocale.eclosiaGrid.getString(context),
      AppLocale.eclosiaBuildFolder.getString(context),
      AppLocale.eclosiaBackground.getString(context),
      AppLocale.settings.getString(context),
      'RomM',
      AppLocale.androidApps.getString(context),
      if (_library.selected != null)
        AppLocale.eclosiaArtwork.getString(context),
    ];
    final index = await EclosiaChoiceDialog.show(context, 'Eclosia', labels);
    if (!mounted || index == null) return;
    switch (index) {
      case 0:
        await _library.refresh();
      case 1:
        final row = await EclosiaChoiceDialog.show(context, labels[1], [
          for (var r = 2; r <= 6; r++) '$r',
        ]);
        if (row != null) await _library.setRows(row + 2);
      case 2:
        final path = await FilePicker.getDirectoryPath();
        if (path != null && mounted) await _library.setBuildFolder(path);
      case 3:
        final file = await FilePicker.pickFile(type: FileType.image);
        if (file?.path case final String path) {
          await _library.setBackground(path);
        }
      case 4:
        AppNavigation.goToTab(AppTabs.settings);
      case 5:
        AppNavigation.goToTab(AppTabs.romm);
      case 6:
        AppNavigation.goToTab(AppTabs.androidApps);
      case 7:
        final target = _library.target;
        final slot = await EclosiaChoiceDialog.show(context, labels[7], [
          AppLocale.eclosiaIcon.getString(context),
          AppLocale.eclosiaHero.getString(context),
          AppLocale.eclosiaLogo.getString(context),
        ]);
        if (slot == null || !mounted) break;
        final file = await FilePicker.pickFile(type: FileType.image);
        if (file?.path != null && mounted && target == _library.target) {
          await _library.importImage(
            ['icon', 'hero', 'logo'][slot],
            file!.path!,
          );
        }
    }
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed && _ready && !_library.busy) {
      unawaited(_library.refresh());
    }
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    GamepadNavigationManager.popLayer('eclosia-home');
    _nav.dispose();
    _library.removeListener(_changed);
    _library.dispose();
    _scroll.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final labels = [
      AppLocale.eclosiaPlatforms.getString(context),
      AppLocale.eclosiaAll.getString(context),
      AppLocale.eclosiaApps.getString(context),
    ];
    return Theme(
      data: ThemeData.dark(useMaterial3: true).copyWith(
        textTheme: ThemeData.dark().textTheme.apply(
          fontFamily: 'EclosiaNunito',
        ),
      ),
      child: PopScope(
        canPop: false,
        onPopInvokedWithResult: (didPop, result) {
          if (!didPop) _library.back();
        },
        child: Stack(
          fit: StackFit.expand,
          children: [
            EclosiaBackdrop(image: _library.background),
            SafeArea(
              child: Column(
                children: [
                  if (_library.platform != null)
                    Row(
                      children: [
                        IconButton(
                          onPressed: _library.back,
                          icon: const Icon(
                            Icons.arrow_back,
                            color: EclosiaStyle.ink,
                          ),
                        ),
                        Text(
                          _library.platform!,
                          style: TextStyle(
                            fontSize: 18.sp,
                            fontWeight: FontWeight.w800,
                            color: EclosiaStyle.ink,
                          ),
                        ),
                      ],
                    ),
                  if (_library.loading)
                    const LinearProgressIndicator(color: EclosiaStyle.focus),
                  Expanded(
                    child: _library.count == 0
                        ? Center(
                            child: Text(
                              _library.error ??
                                  AppLocale.eclosiaEmpty.getString(context),
                              style: const TextStyle(color: EclosiaStyle.ink),
                              textAlign: TextAlign.center,
                            ),
                          )
                        : GridView.builder(
                            controller: _scroll,
                            scrollDirection: Axis.horizontal,
                            padding: EdgeInsets.all(14.w),
                            gridDelegate:
                                SliverGridDelegateWithFixedCrossAxisCount(
                                  crossAxisCount: _library.rows,
                                  mainAxisSpacing: 20.w,
                                  crossAxisSpacing: 20.h,
                                ),
                            itemCount: _library.count,
                            itemBuilder: (context, index) {
                              final entry = _library.folders
                                  ? null
                                  : _library.entries[index];
                              final platform =
                                  entry?.platform ?? _library.platforms[index];
                              final title = entry?.title ?? platform;
                              Widget icon = EclosiaImage(
                                (entry == null
                                        ? null
                                        : _library.iconFor(entry)) ??
                                    EclosiaStyle.art(platform, 'icon'),
                              );
                              if (entry != null &&
                                  _library.iconFor(entry) == null &&
                                  entry.remote != null) {
                                final urls = _library.romm.service
                                    .tileCoverUrlCandidates(entry.remote!);
                                if (urls.isNotEmpty) {
                                  icon = Image(
                                    image: RommCoverImage(
                                      urls.first,
                                      _library.romm.service,
                                    ),
                                    fit: BoxFit.contain,
                                    errorBuilder: (_, _, _) => EclosiaImage(
                                      EclosiaStyle.art(platform, 'icon'),
                                    ),
                                  );
                                }
                              }
                              return Semantics(
                                label: title,
                                selected: _library.focus == index,
                                button: true,
                                child: GestureDetector(
                                  onTap: () {
                                    if (_library.focus == index) {
                                      unawaited(_library.open());
                                    } else {
                                      _library.select(index);
                                    }
                                  },
                                  onLongPress: () {
                                    _library.select(index);
                                    unawaited(_library.open());
                                  },
                                  child: Stack(
                                    fit: StackFit.expand,
                                    children: [
                                      icon,
                                      if (entry != null)
                                        Align(
                                          alignment: Alignment.bottomRight,
                                          child: Icon(
                                            entry.nativeBuild
                                                ? Icons.build_circle_outlined
                                                : entry.installed
                                                ? Icons.check_circle_outline
                                                : Icons.cloud_download_outlined,
                                            color: EclosiaStyle.focus,
                                            size: 20.w,
                                          ),
                                        ),
                                      if (_library.focus == index)
                                        const EclosiaCorners(),
                                    ],
                                  ),
                                ),
                              );
                            },
                          ),
                  ),
                  Container(
                    margin: EdgeInsets.fromLTRB(28.w, 6.h, 28.w, 8.h),
                    padding: EdgeInsets.all(6.w),
                    decoration: BoxDecoration(
                      color: EclosiaStyle.surface,
                      borderRadius: BorderRadius.circular(24.r),
                      boxShadow: [
                        BoxShadow(
                          color: Colors.black.withValues(alpha: 0.7),
                          blurRadius: 16.r,
                        ),
                      ],
                    ),
                    child: Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        for (var index = 0; index < labels.length; index++)
                          IconButton(
                            tooltip: labels[index],
                            onPressed: () => unawaited(
                              _library.changeSection(index - _library.section),
                            ),
                            icon: Icon(
                              [
                                Icons.folder_rounded,
                                Icons.sports_esports_rounded,
                                Icons.apps_rounded,
                              ][index],
                              color: index == _library.section
                                  ? EclosiaStyle.focus
                                  : EclosiaStyle.ink,
                            ),
                          ),
                        IconButton(
                          tooltip: AppLocale.settings.getString(context),
                          onPressed: _menu,
                          icon: const Icon(
                            Icons.menu_rounded,
                            color: EclosiaStyle.focus,
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
            if (_library.detail && !_library.config.isSecondaryActive)
              const Positioned.fill(child: EclosiaStage()),
          ],
        ),
      ),
    );
  }
}
