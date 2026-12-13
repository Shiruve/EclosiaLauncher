import 'dart:io';

import 'package:flutter/material.dart';
import 'package:flutter_screenutil/flutter_screenutil.dart';

abstract final class EclosiaStyle {
  static const background = Color(0xff050507);
  static const surface = Color(0xff1a171f);
  static const focus = Color(0xffe092ff);
  static const ink = Color(0xfff6f1ff);
  static const muted = Color(0xffb7aebe);
  static const assetPlatforms = {
    'switch',
    'n3ds',
    'nds',
    'gc',
    'wii',
    'wiiu',
    'gba',
    'gb',
    'gbc',
    'nes',
    'snes',
    'n64',
    'psx',
    'ps2',
    'ps3',
    'psp',
    'psvita',
    'dreamcast',
    'saturn',
    'genesis',
    'mastersystem',
    'gamegear',
    'android',
    'steam',
    'windows',
    'rpgmaker',
  };
  static String? art(String? platform, String kind) =>
      assetPlatforms.contains(platform)
      ? 'assets/eclosia/platforms/$platform/$kind.png'
      : null;
}

class EclosiaImage extends StatelessWidget {
  final String? path;
  final BoxFit fit;
  const EclosiaImage(this.path, {super.key, this.fit = BoxFit.contain});
  @override
  Widget build(BuildContext context) {
    final value = path;
    if (value == null || value.isEmpty) return const SizedBox.shrink();
    Widget fallback(BuildContext _, Object _, StackTrace? _) =>
        const SizedBox.shrink();
    if (value.startsWith('assets/')) {
      return Image.asset(value, fit: fit, errorBuilder: fallback);
    }
    return Image.file(File(value), fit: fit, errorBuilder: fallback);
  }
}

class EclosiaBackdrop extends StatelessWidget {
  final String? image;
  const EclosiaBackdrop({super.key, this.image});
  @override
  Widget build(BuildContext context) => Stack(
    fit: StackFit.expand,
    children: [
      const ColoredBox(color: EclosiaStyle.background),
      if (image != null)
        Opacity(opacity: 0.4, child: EclosiaImage(image, fit: BoxFit.cover)),
      CustomPaint(painter: _Dots(16.w)),
    ],
  );
}

class _Dots extends CustomPainter {
  final double pitch;
  _Dots(this.pitch);
  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()..color = const Color(0xff282230);
    for (double x = 0; x < size.width; x += pitch) {
      for (double y = 0; y < size.height; y += pitch) {
        canvas.drawCircle(Offset(x, y), 0.8.w, paint);
      }
    }
  }

  @override
  bool shouldRepaint(_Dots oldDelegate) => oldDelegate.pitch != pitch;
}

class EclosiaCorners extends StatelessWidget {
  const EclosiaCorners({super.key});
  @override
  Widget build(BuildContext context) =>
      IgnorePointer(child: CustomPaint(painter: _Corners(5.w)));
}

class _Corners extends CustomPainter {
  final double stroke;
  _Corners(this.stroke);
  @override
  void paint(Canvas canvas, Size size) {
    final length = size.shortestSide * 0.17;
    final path = Path();
    for (final dx in [0.0, size.width]) {
      for (final dy in [0.0, size.height]) {
        final sx = dx == 0 ? 1 : -1;
        final sy = dy == 0 ? 1 : -1;
        path.moveTo(dx + sx * length, dy);
        path.lineTo(dx + sx * stroke, dy);
        path.quadraticBezierTo(dx, dy, dx, dy + sy * stroke);
        path.lineTo(dx, dy + sy * length);
      }
    }
    final paint = Paint()
      ..style = PaintingStyle.stroke
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round
      ..strokeWidth = stroke * 2
      ..color = EclosiaStyle.focus
      ..maskFilter = MaskFilter.blur(BlurStyle.normal, stroke * 2);
    canvas.drawPath(path, paint);
    paint
      ..maskFilter = null
      ..strokeWidth = stroke
      ..color = EclosiaStyle.focus;
    canvas.drawPath(path, paint);
    paint
      ..strokeWidth = stroke * 0.3
      ..color = Colors.white;
    canvas.drawPath(path, paint);
  }

  @override
  bool shouldRepaint(_Corners oldDelegate) => oldDelegate.stroke != stroke;
}
