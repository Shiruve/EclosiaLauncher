import 'dart:convert';
import 'dart:io';
import 'dart:typed_data';

import 'package:crypto/crypto.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';

class EclosiaArtRepository {
  Future<String> save(String key, String slot, Uint8List bytes) async {
    final root = await getApplicationSupportDirectory();
    final id = sha256.convert(utf8.encode(key)).toString();
    final file = File(
      p.join(
        root.path,
        'eclosia-art',
        id,
        '$slot-${DateTime.now().microsecondsSinceEpoch}.img',
      ),
    );
    await file.parent.create(recursive: true);
    await file.writeAsBytes(bytes, flush: true);
    return file.path;
  }

  Future<String> import(String key, String slot, String source) async =>
      save(key, slot, await File(source).readAsBytes());
}
