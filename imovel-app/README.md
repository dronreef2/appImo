# Imóvel Pro - App Imobiliário Android

Aplicativo Android nativo para gestão e vendas de imóveis, desenvolvido com Kotlin e Jetpack Compose.

## 🏗️ Arquitetura

- **Pattern:** MVVM + Clean Architecture
- **UI:** Jetpack Compose + Material Design 3
- **DI:** Hilt (Dagger)
- **Database:** Room + Firebase Firestore
- **Auth:** Firebase Authentication
- **Storage:** Firebase Storage

## 📋 Pré-requisitos

- Android Studio Hedgehog (2023.1.1) ou superior
- JDK 17
- Android SDK 34
- Conta Firebase configurada

## 🔧 Configuração Inicial

### 1. Firebase Setup

1. Acesse o [Firebase Console](https://console.firebase.google.com/)
2. Crie um novo projeto ou use um existente
3. Adicione um app Android com o package name: `com.imobiliario.app`
4. Baixe o arquivo `google-services.json`
5. Coloque o arquivo em `app/google-services.json`

### 2. Habilitar Serviços Firebase

No Firebase Console, habilite:
- **Authentication** → Email/Password
- **Cloud Firestore** → Criar banco de dados em modo teste
- **Storage** → Criar bucket padrão
- **Crashlytics** (opcional)
- **Analytics** (opcional)

### 3. Google Maps API Key

1. Acesse o [Google Cloud Console](https://console.cloud.google.com/)
2. Habilite a **Maps SDK for Android**
3. Habilite a **Places API**
4. Crie uma API Key
5. Adicione a key no `local.properties`:

```properties
MAPS_API_KEY=SUA_API_KEY_AQUI
```

6. Configure no `AndroidManifest.xml`:
```xml
<meta-data
    android:name="com.google.android.geo.API_KEY"
    android:value="${MAPS_API_KEY}" />
```

### 4. Keystore para Release

Para gerar o keystore de release:

```bash
keytool -genkey -v -keystore keystore/release.jks -keyalg RSA -keysize 4096 -validity 9125 -alias upload
```

Configure as variáveis de ambiente:
```bash
export KEYSTORE_PASSWORD=sua_senha
export KEY_PASSWORD=sua_senha_key
```

## 🚀 Compilação

### Debug
```bash
./gradlew assembleDebug
```

### Release
```bash
./gradlew assembleRelease
```

## 📱 Instalação via Sideload

1. Compile o APK release
2. Localize o APK em: `app/build/outputs/apk/release/app-release.apk`
3. Transfira o arquivo para o dispositivo Android
4. Habilite "Fontes Desconhecidas" nas configurações
5. Instale o APK

## 📂 Estrutura do Projeto

```
app/src/main/java/com/imobiliario/
├── core/
│   ├── di/              # Módulos Hilt
│   ├── network/         # Configuração de rede
│   ├── database/        # Configuração Room
│   └── utils/           # Utilidades
├── data/
│   ├── local/           # Room DAO e Entities
│   ├── remote/          # APIs e DTOs
│   └── repository/      # Implementação de repositories
├── domain/
│   ├── model/           # Modelos de domínio
│   └── usecase/         # Casos de uso
└── presentation/
    ├── auth/            # Telas de autenticação
    ├── imoveis/         # Telas de imóveis
    ├── leads/           # Telas de leads
    ├── funil/           # Tela de funil
    ├── components/      # Componentes reutilizáveis
    ├── theme/           # Tema Material 3
    └── navigation/      # Navegação
```

## 🧪 Testes

### Unit Tests
```bash
./gradlew test
```

### UI Tests
```bash
./gradlew connectedAndroidTest
```

## 📦 Dependências Principais

- **Jetpack Compose:** UI declarativa
- **Hilt:** Injeção de dependência
- **Room:** Banco de dados local
- **Retrofit:** Cliente HTTP
- **Coil:** Carregamento de imagens
- **Firebase:** Auth, Firestore, Storage
- **Google Maps:** Mapas e localização
- **WorkManager:** Tarefas em background

## ⚖️ LGPD e Segurança

- Criptografia de dados sensíveis (EncryptedSharedPreferences)
- TLS 1.3 para comunicações
- Política de privacidade in-app
- Sistema de consentimento granular
- Funcionalidade de exclusão de dados

## 📋 Fases de Desenvolvimento

### ✅ Fase 1 - MVP (Atual)
- [x] Setup do projeto
- [x] Autenticação (Login/Registro)
- [ ] Cadastro de Imóveis
- [ ] Gestão de Leads
- [ ] Funil de Vendas
- [ ] Interface Base

### 🔄 Fase 2 - Expansão Comercial
- [ ] Google Maps integrado
- [ ] Sistema de Propostas
- [ ] Assinatura Digital
- [ ] Automação de Comunicação
- [ ] Agendamento de Visitas
- [ ] Dashboard Analytics

### 📅 Fase 3 - Marketing & Integrações
- [ ] Integração Portais (VivaReal, ZAP, OLX)
- [ ] Automação de Marketing
- [ ] Compartilhamento Social
- [ ] Gestão de Comissões

## 📄 Licença

Proprietary - Todos os direitos reservados

## 👥 Autor

MiniMax Agent - Desenvolvimento de Software

---

## 🔗 Links Úteis

- [Documentação Android](https://developer.android.com/)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Firebase](https://firebase.google.com/docs)
- [Material Design 3](https://m3.material.io/)

## 📞 Suporte

Para suporte, entre em contato através do email do desenvolvedor.
