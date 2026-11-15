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

Etapa 3: entre com `login root root` (credenciais iniciais do simulador). Usuários e grupos são criados com `groupadd nome` e `useradd nome senha grupo`. `chmod caminho 640` define permissões octais; `chown` e `chgrp` são administrativos. `encrypt_file` e `decrypt_file` controlam o estado de criptografia para leitura; o conteúdo gravado nos discos físicos simulados é sempre cifrado com AES-GCM. `antivirus_scan` verifica os hashes SHA-256 registrados durante a sessão.

Exemplo: `login root root`, `groupadd alunos`, `useradd gustavo senha alunos`, `mkdir /home`, `chmod /home 777`, `logout`, `login gustavo senha`, `create /home/nota.txt 4KB`, `encrypt_file /home/nota.txt`, `cat /home/nota.txt`.

Tamanhos aceitos: bytes, `KB` e `MB`; por exemplo, `create /home/teste.txt 10KB`. 
