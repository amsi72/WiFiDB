# WiFiDB

Cofre **100% offline** para gerenciamento seguro de redes e senhas Wi-Fi no Android, construído em **Kotlin** e **Jetpack Compose (Material 3)**.

## Principais Recursos

- **Cofre local criptografado:** redes e senhas armazenadas em arquivo privado criptografado com **AES-256-GCM** usando chave protegida pelo **Android Keystore**.
- **Autenticação forte:** desbloqueio por **Biometria ou Credencial do Dispositivo** (`androidx.biometric`) ou **Senha Mestra** armazenada apenas como hash **PBKDF2WithHmacSHA256** (120.000 iterações + salt aleatório), com proteção contra força bruta.
- **Proteção de tela:** `FLAG_SECURE` ativo por padrão (configurável) e bloqueio automático configurável ao enviar o app para segundo plano (`ProcessLifecycleOwner`).
- **Leitura e geração de QR Code Wi-Fi:** scanner em tempo real via **CameraX + ZXing**, importação da Galeria sem bloqueio da UI e geração de QR Code compatível com `WPA/WPA2`, `WPA3 (SAE)`, `WEP` e redes abertas/ocultas.
- **Cópia segura:** marcação `ClipDescription.EXTRA_IS_SENSITIVE` no Android 13+.
- **Exportação e Backup:** exportação em **PDF** (com quebra automática de linha), **TXT** e **JSON**, além de backup criptografado em **AES-256-GCM** com suporte a mesclagem ou substituição.

## Build Local

Requer **Android SDK 35** e **JDK 17+**:

```bash
gradle testDebugUnitTest lintDebug assembleDebug
```

Para assinatura de release no GitHub Actions, configure os secrets do repositório:
- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`
