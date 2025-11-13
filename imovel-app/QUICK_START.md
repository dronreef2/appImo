# ⚡ QUICK START - Imóvel Pro

## 🚀 Começar em 5 Minutos

### 1️⃣ Abrir Projeto
```bash
# Abra o Android Studio
# File → Open → Selecione a pasta: imovel-app/
# Aguarde o Gradle Sync
```

### 2️⃣ Configurar Firebase (OBRIGATÓRIO)
```
1. Acesse: https://console.firebase.google.com/
2. Crie novo projeto: "Imovel-Pro"
3. Adicione app Android:
   - Package: com.imobiliario.app
   - App name: Imóvel Pro
4. Baixe google-services.json
5. Substitua: imovel-app/app/google-services.json

6. No Console Firebase, habilite:
   ✅ Authentication → Email/Password
   ✅ Firestore Database → Modo teste
   ✅ Storage → Criar bucket
```

### 3️⃣ Configurar Firestore Rules
```javascript
// No Firebase Console → Firestore → Rules
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /usuarios/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```

### 4️⃣ Rodar o App
```bash
# Conecte dispositivo Android ou inicie emulador
# Clique em "Run" (▶️) no Android Studio
# OU
./gradlew installDebug
```

### 5️⃣ Testar
```
1. App abre (SplashScreen 2s)
2. Tela de Login aparece
3. Clique "Cadastre-se"
4. Preencha formulário
5. Criar conta → Sucesso!
6. Verifique usuário no Firebase Console
```

---

## 🆘 Problemas Comuns

### ❌ Erro: "google-services.json not found"
**Solução:** Substitua o arquivo placeholder pelo real do Firebase

### ❌ Erro: "Default FirebaseApp is not initialized"
**Solução:** 
1. Verifique se google-services.json está em app/
2. Faça Gradle Sync
3. Clean + Rebuild

### ❌ Erro de compilação Gradle
**Solução:**
```bash
./gradlew clean
./gradlew build
```

### ❌ Erro ao criar conta: "Network error"
**Solução:**
1. Verifique internet
2. Confirme que Firebase Auth está habilitado
3. Veja logs do Android Studio

---

## 📱 Requisitos Mínimos

- **Android Studio:** Hedgehog (2023.1.1)+
- **JDK:** 17
- **Android SDK:** 34
- **Dispositivo:** Android 8.0+ (API 26+)
- **Internet:** Obrigatório (Firebase)

---

## 🎯 O que está funcionando AGORA

✅ Splash Screen com navegação automática  
✅ Tela de Login (email + senha)  
✅ Tela de Registro (cadastro completo)  
✅ Validações de formulário  
✅ Criação de usuário no Firebase  
✅ Persistência de dados no Firestore  
✅ Dark/Light mode automático  
✅ Navegação entre telas  

---

## 📚 Documentação Completa

- **README.md** - Setup detalhado
- **DEVELOPMENT_STATUS.md** - Roadmap e próximos passos
- **SETUP_COMPLETO.md** - Tudo que foi implementado
- **ARQUIVOS_CRIADOS.md** - Lista de todos os arquivos

---

## 🔜 Próximo Passo

Implementar **FASE 1.2: Cadastro de Imóveis**

Veja instruções em: `DEVELOPMENT_STATUS.md`

---

**Dúvidas?** Consulte o README.md completo!
