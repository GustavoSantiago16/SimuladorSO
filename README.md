# Simulador de Sistema Operacional

## Descrição

Simulador desenvolvido em Java que reúne módulos acadêmicos de um sistema operacional, incluindo sistema de arquivos, entrada e saída, segurança, memória e processos.

## Como executar

- Requer Java 21.
- Abra o projeto em uma IDE.
- Execute `src/main/java/simulador/Main.java`.
- O sistema inicia diretamente no Menu Interativo.
- Usuário padrão: `root` / senha: `root`.

## Funcionalidades implementadas

### Sistema de Arquivos

- Arquivos e diretórios em um sistema de arquivos virtual.
- Criar, remover, atualizar, listar e visualizar a árvore de diretórios.

### Entrada e Saída

- Gerenciamento de requisições de E/S.
- Escalonamento FCFS.
- RAID 1, simulação de falha e recuperação de disco.

### Segurança

- Login e gerenciamento de usuários.
- Grupos e permissões de acesso.
- Criptografia e verificação de integridade por hash.

### Memória

- Memória virtual paginada.
- Page Fault e carregamento sob demanda.
- Substituição de páginas LRU.

### Processos

- Criação e execução de processos.
- Estados de processo.
- Escalonamento por prioridade com Round Robin.
- Mutex e métricas de execução.

## Observação

O simulador utiliza um sistema de arquivos virtual próprio. As operações não criam arquivos reais no computador.
