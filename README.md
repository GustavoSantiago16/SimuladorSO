# Simulador de Sistema Operacional — Etapa 1

Simulador de sistema de arquivos em Java 21, executado pelo terminal e sem dependências externas.

## Executar

No PowerShell, na pasta do projeto:

```powershell
javac --release 21 -d out src/main/java/simulador/*.java
java -cp out simulador.Main
```

Digite `help` para consultar os comandos e `exit` para encerrar.

## Comandos

`mkdir caminho`, `create caminho tamanho`, `ls [caminho]`, `tree [caminho]`, `cd caminho`, `pwd`, `rm arquivo`, `rmdir diretorio-vazio`, `rename caminho novo-nome`, `cat arquivo`, `update arquivo tamanho` e `fs_status`.

Etapa 2: `io_queue` lista as requisições pendentes; `schedule` atende a fila usando FCFS; `raid_status` mostra o RAID 1; `fail_disk 1` ou `fail_disk 2` simula a falha de um disco; `recover` reconstrói o espelho usando um disco disponível. Leituras e gravações do simulador passam pelo `GerenciadorIO`.

## Etapa 3 - Segurança, Usuários e Proteção de Dados

Nesta etapa foi implementado um sistema básico de segurança no simulador.

O sistema possui dois modos de execução:
- MODO_KERNEL: utilizado pelo usuário root, que possui permissões administrativas.
- MODO_USUARIO: utilizado pelos demais usuários, com acesso limitado.

O usuário inicial do sistema é:

login:
root

senha:
root

Novos usuários e grupos podem ser criados pelo usuário root utilizando:

groupadd nome_do_grupo

useradd nome senha grupo

O controle de acesso aos arquivos utiliza permissões no formato octal (como 640), permitindo definir quem pode ler, escrever ou executar cada arquivo.

Os comandos administrativos de alteração de permissões e propriedade são:

chmod caminho permissão

chown caminho usuário

chgrp caminho grupo

O simulador também possui proteção de dados através de criptografia. Arquivos podem ser criptografados e descriptografados utilizando:

encrypt_file arquivo

decrypt_file arquivo

Os dados armazenados nos discos físicos simulados são mantidos de forma criptografada.

Por fim, foi implementado um sistema de verificação de integridade semelhante a um antivírus. O comando:

antivirus_scan

analisa os arquivos do sistema comparando seus hashes de segurança e identifica possíveis alterações não autorizadas.

Exemplo: `login root root`, `groupadd alunos`, `useradd gustavo senha alunos`, `mkdir /home`, `chmod /home 777`, `logout`, `login gustavo senha`, `create /home/nota.txt 4KB`, `encrypt_file /home/nota.txt`, `cat /home/nota.txt`.

Tamanhos aceitos: bytes, `KB` e `MB`; por exemplo, `create /home/teste.txt 10KB`. 

## Etapa 4 - Gerenciamento de Memória

A simulação de memória usa área reservada de 64 KB (8 KB reservados ao kernel), RAM dinâmica paginada de 32 KB e swap de 128 KB. O tamanho de página e quadro é 4 KB. Processos usam a área dinâmica por padrão ou podem solicitar alocação contígua com o modo `reserved`.

Comandos: `create_process pid tamanho [reserved|dynamic]`, `terminate_process pid`, `memory_status [--reserved]`, `memory_compact --reserved`, `translate_address pid endereço`, `execute_step pid [endereço]` e `ram_status`. Endereços são inteiros em bytes. A área dinâmica usa carregamento sob demanda e substituição LRU.

Exemplo: `login root root`, `create_process p1 20KB dynamic`, `translate_address p1 0`, `translate_address p1 4096`, `execute_step p1`, `ram_status`, `create_process p2 12KB reserved`, `memory_status --reserved`, `memory_compact --reserved`, `terminate_process p1`.
