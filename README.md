# Desenvolvimento Backend

Código final Desenvolvido por Camila Vincensi 

Nessa ultima feature foi implementado a autenticação por telefone e a adição de avatar

Todos os detalhes foram apresentados no video abeixo.

## Video apresentação

* https://youtu.be/b2zyFtc0rlc

## Repositorios

* https://github.com/camilavincensi/Backend-dev-Cloud-AWS
* https://github.com/camilavincensi/Frontend-dev-Cloud-AWS

## Modificações

No backend, os principais arquivos foram:
* User.kt: adiciona username, birthDate, avatar, telefone e campos pendentes.
* UserRepository.kt: adiciona busca por username.
* CreateUserRequest.kt: recebe username e birthDate no cadastro.
* UpdateUserRequest.kt: recebe username e birthDate na atualização.
* UserResponse.kt: devolve username, birthDate e avatar.
* UserService.kt: aplica validações, atualização pendente, confirmação e geração de avatar.
* UserController.kt: adiciona os novos campos ao fluxo e cria o endpoint de avatar.
* AvatarService.kt: implementa Gravatar, UI Avatars, conversão para PNG e upload no S3.
* AvatarConfig.kt e AvatarProperties.kt: configuram S3 e propriedades do avatar.
* application.yaml: adiciona configurações do avatar/S3.
* build.gradle.kts: adiciona dependência do AWS SDK S3.# Backend-dev-Cloud-AWS
