import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

void main() {
  runApp(const MyApp());
}

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'My Autofill Service',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(useMaterial3: true),
      home: const HomePage(),
    );
  }
}

class HomePage extends StatelessWidget {
  const HomePage({super.key});

  static const _channel = MethodChannel('autofill_service_channel');

  Future<void> _openAutofillSettings(BuildContext context) async {
    try {
      await _channel.invokeMethod('openAutofillSettings');
    } catch (e) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Błąd: $e')),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Autofill Service Test'),
      ),
      body: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text(
              'To jest szkielet aplikacji, która ma działać jako Android Autofill Service.',
            ),
            const SizedBox(height: 16),
            FilledButton(
              onPressed: () => _openAutofillSettings(context),
              child: const Text('Ustaw tę aplikację jako Autofill Service'),
            ),
            const SizedBox(height: 24),
            const Text(
              'Po włączeniu usługi przetestujemy logowanie wywołań onFillRequest i onSaveRequest.',
            ),
          ],
        ),
      ),
    );
  }
}