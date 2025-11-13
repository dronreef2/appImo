# Firebase Production Configuration Guide
# Configuração de produção para Firebase

## Firebase Console Setup

### 1. Projeto Firebase Production
```
Nome do Projeto: imovel-pro-production
Região: us-central1 (Iowa)
Console URL: https://console.firebase.google.com/project/imovel-pro-production
```

### 2. Configuração de Produtos

#### Authentication
- **Métodos habilitados:**
  - Email/Password (recomendado)
  - Google (opcional)
  - Apple (para iOS futuro)

- **Configurações:**
  - Email verification: Habilitado
  - Password reset: Habilitado  
  - Multiple accounts per email: Desabilitado
  - User deletion: Habilitado

- **Templates de email:**
  - Email verification
  - Password reset
  - Email change verification

#### Firestore Database
- **Configuração:**
  - Modo: Native
  - Região: southamerica-east1 (São Paulo)
  - Regras de segurança configuradas

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Usuários podem acessar apenas seus próprios dados
    match /users/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
    
    // Propriedades - acesso baseado em proprietário
    match /properties/{propertyId} {
      allow read, write: if request.auth != null && 
        (request.auth.uid == resource.data.ownerId || 
         request.auth.uid in resource.data.sharedWith);
    }
    
    // Leads - acesso baseado em proprietário
    match /leads/{leadId} {
      allow read, write: if request.auth != null && 
        request.auth.uid == resource.data.ownerId;
    }
    
    // Oportunidades - acesso baseado em proprietário
    match /opportunities/{opportunityId} {
      allow read, write: if request.auth != null && 
        request.auth.uid == resource.data.ownerId;
    }
  }
}
```

#### Storage
- **Configuração:**
  - Região: southamerica-east1 (São Paulo)
  - Bucket: imovel-pro-production.appspot.com

```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /{allPaths=**} {
      allow read, write: if request.auth != null;
    }
    
    // Imagens de usuário restritas
    match /users/{userId}/profile/{allPaths=**} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
    
    // Imagens de propriedades
    match /properties/{propertyId}/{allPaths=**} {
      allow read, write: if request.auth != null && 
        (request.auth.uid == resource.data.ownerId || 
         request.auth.uid in resource.data.sharedWith);
    }
  }
}
```

### 3. Environment Variables (Secrets)

#### Firebase Project Settings
```json
{
  "api_key": "AIzaSyDEVELOPMENT_KEY_PLACEHOLDER",
  "auth_domain": "imovel-pro-production.firebaseapp.com",
  "project_id": "imovel-pro-production",
  "storage_bucket": "imovel-pro-production.appspot.com",
  "messaging_sender_id": "123456789012",
  "app_id": "1:123456789012:android:abcdef123456789012"
}
```

#### Security Rules & Access
```yaml
# Firebase Security Rules
# Authentication Service Account
GOOGLE_APPLICATION_CREDENTIALS: "/path/to/service-account-key.json"

# API Configuration
FIREBASE_API_KEY: "AIzaSyDEVELOPMENT_KEY_PLACEHOLDER"
FIREBASE_AUTH_DOMAIN: "imovel-pro-production.firebaseapp.com"
FIREBASE_PROJECT_ID: "imovel-pro-production"
FIREBASE_STORAGE_BUCKET: "imovel-pro-production.appspot.com"
FIREBASE_MESSAGING_SENDER_ID: "123456789012"
FIREBASE_APP_ID: "1:123456789012:android:abcdef123456789012"

# Firestore Configuration
FIREBASE_FIRESTORE_URL: "https://imovel-pro-production-default-rtdb.firebaseio.com"
FIREBASE_FIRESTORE_REALTIME_URL: "https://imovel-pro-production.firebaseio.com"

# Cloud Storage Configuration  
FIREBASE_STORAGE_REGION: "southamerica-east1"
FIREBASE_STORAGE_EMULATOR_HOST: "10.0.2.2:9199"
```

### 4. Monitoring & Analytics

#### Firebase Crashlytics
- **Configuração:**
  - Automatic collection: Habilitado
  - Custom keys: Habilitado
  - User logs: Habilitado

#### Firebase Analytics
- **Eventos customizados:**
  - property_view
  - lead_created
  - opportunity_closed
  - user_registration
  - app_opened

#### Performance Monitoring
- **Configuração:**
  - Web Vitals: Habilitado
  - Custom traces: Habilitado
  - Automatic traces: Habilitado

### 5. Backup & Recovery

#### Firestore Backup
```bash
# Comando para backup diário
gcloud firestore export gs://imovel-pro-backups/$(date +%Y%m%d)

# Comando para restore
gcloud firestore import gs://imovel-pro-backups/20250101/
```

#### Cloud Storage Backup
```bash
# Backup automático
gsutil -m cp -r gs://imovel-pro-production.appspot.com gs://imovel-pro-backups/
```

### 6. Cost Management

#### Firestore Usage Limits
- **Reads per day:** 250,000
- **Writes per day:** 150,000  
- **Deletes per day:** 50,000
- **Documents:** 10,000,000

#### Storage Limits
- **Storage:** 10 GB
- **Downloads per month:** 50 GB
- **Uploads per month:** 10 GB

#### Cloud Functions Limits
- **Invocations per month:** 2,000,000
- **Compute time per month:** 400,000 GB-seconds
- **Memory allocation:** 128-512 MB

### 7. Security Best Practices

#### Service Account Configuration
```yaml
serviceAccount: "firebase-adminsdk-xxxxx@imovel-pro-production.iam.gserviceaccount.com"
roles:
  - firebase.admin
  - firebase.developer
  - cloud.firestore.admin
  - storage.admin
  - analytics.admin
```

#### Network Security
```yaml
# API Security
api_rates:
  per_user_per_minute: 60
  per_ip_per_hour: 1000
  
# Access Control
access_control:
  max_concurrent_users: 1000
  session_timeout: 3600  # 1 hour
```

### 8. Production Checklist

- [ ] Projeto Firebase criado e configurado
- [ ] Autenticação configurada (Email/Password)
- [ ] Firestore com regras de segurança implementadas
- [ ] Storage com configuração regional (São Paulo)
- [ ] Crashlytics habilitado e configurado
- [ ] Analytics com eventos customizados
- [ ] Performance Monitoring ativado
- [ ] Backups automatizados configurados
- [ ] Service account criado e com permissões corretas
- [ ] Rate limiting configurado
- [ ] Monitoring e alertas configurados
- [ ] Logs e métricas de produção ativos

### 9. Deployment Commands

```bash
# Deploy Firestore rules
firebase deploy --only firestore

# Deploy Storage rules  
firebase deploy --only storage

# Deploy Cloud Functions
firebase deploy --only functions

# Deploy Hosting
firebase deploy --only hosting

# Deploy all
firebase deploy
```

### 10. Monitoring Commands

```bash
# Check Firestore usage
gcloud firestore get-indexes

# Check storage usage
gsutil du -h gs://imovel-pro-production.appspot.com

# Check functions logs
gcloud functions logs read --limit=50

# Monitor analytics events
firebase functions:config:get analytics.events
```