import 'package:sub_screen/shared_state_manager.dart';

class EclosiaSceneState extends SharedState<Map<String, dynamic>> {
  static final EclosiaSceneState instance = EclosiaSceneState._();
  EclosiaSceneState._();

  @override
  Map<String, dynamic> fromJson(Map<String, dynamic> json) => json;

  @override
  Map<String, dynamic>? toJson(Map<String, dynamic>? data) => data;
}

class EclosiaActionState extends SharedState<Map<String, dynamic>> {
  static final EclosiaActionState instance = EclosiaActionState._();
  EclosiaActionState._();

  @override
  Map<String, dynamic> fromJson(Map<String, dynamic> json) => json;

  @override
  Map<String, dynamic>? toJson(Map<String, dynamic>? data) => data;

  void send(String target, String action) => setState({
    'target': target,
    'action': action,
    'nonce': DateTime.now().microsecondsSinceEpoch,
  });
}
