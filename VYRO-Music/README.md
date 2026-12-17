# VYRO Music — Android

Primeira base nativa do VYRO, construída em Kotlin + Jetpack Compose + Media3.

## O que já está nesta primeira base
- Projeto Android nativo (não é uma página web empacotada).
- Leitura da biblioteca de áudio local via MediaStore.
- Abas iniciais: Músicas, Álbuns, Artistas, Pastas e Favoritos (favoritos ainda aguardam persistência).
- Busca por título, artista e álbum.
- Ordenação por título, artista, data/ID e duração.
- Reprodução com Media3 e serviço de sessão para suportar reprodução em segundo plano/notificações.
- Mini player e tela de reprodução.
- Interface escura roxo/magenta inspirada nas referências fornecidas.

## Ainda não implementado
- Carregamento visual real de capas no Compose (o componente atual usa placeholder/gradiente).
- Agrupamento completo de álbuns/artistas/pastas com navegação para todas as faixas.
- Persistência de playlists e favoritos.
- Personalização completa de cores e papel de parede.
- Lumn usando análise de áudio real.
- Letras LRCLIB, sincronização por palavra e editor LRC.
- Temas antigos do Verci adaptados para Android.
- Cofre criptografado.
- Testes em dispositivos físicos.

## Abrir
1. Instale Android Studio (versão recente).
2. Abra esta pasta como projeto.
3. Aguarde o Gradle sincronizar e instalar as dependências.
4. Execute em um dispositivo Android 8.0 ou superior.

O ambiente em que este projeto foi gerado não possui Android SDK/Gradle configurado, então o APK ainda não foi compilado nem testado aqui.

## Privacidade
O app não implementa login, cadastro, telemetria ou API Keys. A permissão de áudio é usada para listar e reproduzir arquivos locais. O serviço Media3 é local. Recursos de rede, como busca de letras, serão opcionais quando implementados.
