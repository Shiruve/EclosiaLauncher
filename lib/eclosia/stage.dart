import 'package:flutter/material.dart';
import 'package:flutter_screenutil/flutter_screenutil.dart';
import 'package:flutter_localization/flutter_localization.dart';

import '../l10n/app_locale.dart';
import 'scene_state.dart';
import 'visuals.dart';

String eclosiaActionLabel(BuildContext context, String action) =>
    switch (action) {
      'play' => AppLocale.play.getString(context),
      'download' => AppLocale.download.getString(context),
      'delete' => AppLocale.eclosiaRemoveLocal.getString(context),
      'link' => AppLocale.eclosiaLinkBuild.getString(context),
      _ => AppLocale.close.getString(context),
    };

class EclosiaStage extends StatelessWidget {
  const EclosiaStage({super.key});
  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: EclosiaSceneState.instance,
    builder: (context, _) {
      final scene = EclosiaSceneState.instance.value ?? <String, dynamic>{};
      final platform = scene['platform'] as String?;
      final detail = scene['detail'] == true;
      final actions = (scene['actions'] as List?)?.cast<String>() ?? [];
      final logo =
          scene['logo'] as String? ??
          (scene['game'] == true ? null : EclosiaStyle.art(platform, 'logo'));
      return Theme(
        data: ThemeData.dark(useMaterial3: true).copyWith(
          textTheme: ThemeData.dark().textTheme.apply(
            fontFamily: 'EclosiaNunito',
          ),
        ),
        child: Scaffold(
          backgroundColor: EclosiaStyle.background,
          body: Stack(
            fit: StackFit.expand,
            children: [
              EclosiaBackdrop(image: scene['background'] as String?),
              EclosiaImage(
                scene['hero'] as String? ?? EclosiaStyle.art(platform, 'hero'),
                fit: BoxFit.contain,
              ),
              if (detail)
                const DecoratedBox(
                  decoration: BoxDecoration(
                    gradient: LinearGradient(
                      begin: Alignment.topCenter,
                      end: Alignment.bottomCenter,
                      colors: [Colors.transparent, EclosiaStyle.background],
                    ),
                  ),
                ),
              Align(
                alignment: Alignment.center,
                child: SizedBox(
                  width: 380.w,
                  height: 160.h,
                  child: logo != null
                      ? EclosiaImage(logo)
                      : Center(
                          child: Text(
                            scene['title'] as String? ?? 'Eclosia',
                            textAlign: TextAlign.center,
                            style: TextStyle(
                              fontFamily: 'EclosiaNunito',
                              fontSize: 25.sp,
                              fontWeight: FontWeight.w900,
                              color: EclosiaStyle.ink,
                            ),
                          ),
                        ),
                ),
              ),
              if (detail)
                Positioned(
                  left: 24.w,
                  right: 24.w,
                  bottom: 16.h,
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      if (scene['description'] case final String description)
                        Text(
                          description,
                          maxLines: 3,
                          overflow: TextOverflow.ellipsis,
                          style: TextStyle(
                            color: EclosiaStyle.ink,
                            fontSize: 12.sp,
                          ),
                        ),
                      if (scene['error'] case final String error)
                        Text(
                          error,
                          maxLines: 3,
                          style: const TextStyle(color: Colors.orangeAccent),
                        ),
                      SizedBox(height: 12.h),
                      Wrap(
                        spacing: 12.w,
                        runSpacing: 8.h,
                        alignment: WrapAlignment.center,
                        children: [
                          for (var index = 0; index < actions.length; index++)
                            SizedBox(
                              width: 130.w,
                              height: 38.h,
                              child: Stack(
                                fit: StackFit.expand,
                                children: [
                                  FilledButton(
                                    style: FilledButton.styleFrom(
                                      backgroundColor: EclosiaStyle.surface,
                                      foregroundColor: EclosiaStyle.ink,
                                      shape: RoundedRectangleBorder(
                                        borderRadius: BorderRadius.circular(
                                          20.r,
                                        ),
                                      ),
                                    ),
                                    onPressed: scene['busy'] == true
                                        ? null
                                        : () =>
                                              EclosiaActionState.instance.send(
                                                scene['target'] as String,
                                                actions[index],
                                              ),
                                    child: Text(
                                      eclosiaActionLabel(
                                        context,
                                        actions[index],
                                      ),
                                      textAlign: TextAlign.center,
                                      style: TextStyle(fontSize: 12.sp),
                                    ),
                                  ),
                                  if (scene['actionFocus'] == index)
                                    const EclosiaCorners(),
                                ],
                              ),
                            ),
                        ],
                      ),
                      if (scene['busy'] == true)
                        const LinearProgressIndicator(
                          color: EclosiaStyle.focus,
                        ),
                    ],
                  ),
                ),
            ],
          ),
        ),
      );
    },
  );
}
