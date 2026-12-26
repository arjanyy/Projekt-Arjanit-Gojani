# Distributed Task Battle System

Projekt Java për lojë me sfida, afat kohor dhe renditje. Katër programe ekzekutohen në procese të veçanta. Task administron sfidat, Solver i paraqet te lojtari, Score vlerëson dhe ruan rezultatet, ndërsa Coordinator regjistron shërbimet dhe shpërndan njoftime.

**Autorët:** Arjanit Gojani dhe Eliona.

## Kompilimi dhe nisja

Kërkohet JDK 17 ose më i ri. Swing, TCP Sockets dhe RMI janë pjesë e JDK-së. Nuk ka biblioteka Java shtesë. Nga dosja `Projekt-Arjanit-Gojani`, hyr në `01_SourceCode` dhe kompilo.

```bash
cd 01_SourceCode
javac --release 17 -encoding UTF-8 -d build common/*.java coordinator/*.java scoreservice/*.java taskservice/*.java solverservice/*.java &&
  cp common/logo.png build/common/
```

Hap një terminal për secilin shërbim dhe hyr në `01_SourceCode` në secilin terminal. Kështu Task gjen `tasks.txt` dhe Score ruan rezultatet në të njëjtën dosje. Ekzekuto një komandë në secilin terminal.

```bash
java -cp build coordinator.CoordinatorServer
java -cp build scoreservice.ScoreGUI
java -cp build taskservice.TaskGUI
java -cp build solverservice.SolverGUI
```


Nis Coordinator, pastaj konfiguro Score dhe kliko `Start Leaderboard`. Te Task, kliko `Start Server`, vendos emrin e lojës dhe konfirmo. Në fund hap Solver dhe kliko `Join Game`. Hap një instancë tjetër të Solver për çdo lojtar.

Për konsolën përdor `scoreservice.ScoreServer`, `taskservice.TaskServer` dhe `solverservice.SolverClient` në komandat e mësipërme. Te TaskServer zgjidh `4` për të nisur lojën. Kur luan nga konsola, përgjigju me `ID përgjigjja`.

## Adresat dhe portat

| Prova | Laptopi A | Laptopi B | Laptopi C |
| --- | --- | --- | --- |
| Lokale | Coordinator, Score, Task dhe Solver | | |
| Dy laptopë | Coordinator, Score dhe Task | Solver | |
| Tre laptopë | Coordinator dhe Task | Score | Solver |

Për provën lokale përdor `127.0.0.1`. Për LAN përdor adresa IPv4 të pajisjeve në të njëjtin rrjet. Në Linux mund të kontrollosh adresat me `ip -4 addr`, në Windows me `ipconfig`.

1. Te ScoreGUI, `This computer’s IP` merr IP-në e laptopit me Score. `Coordinator IP` merr IP-në e A.
2. Te TaskGUI, shkruaj IP-në e A te `Coordinator IP` dhe zgjidh `Find Score Server through Coordinator`.
3. Te SolverGUI, vendos emrin e lojtarit, zbraz `Server Address` dhe vendos IP-në e A te `Coordinator Address`.
4. Në firewall lejo lidhjet hyrëse nga LAN sipas pajisjes. Task dëgjon në TCP 5000, Coordinator në TCP 6000, Score në TCP 1099 (registry) dhe 1100 (objekti RMI).

## Sfidat dhe pikët

Katalogu aktual përmban 15 sfida në 8 raunde dhe vlen gjithsej 210 pikë. Çdo pyetje ka afatin e vet prej 20 deri në 45 sekonda.
Pyetja shtesë për palindromin ruhet te [tasks-extra.txt](tasks-extra.txt) dhe mund të shtohet nga TaskGUI.

Task lexon `tasks.txt` dhe e krijon me 15 sfidat fillestare nëse mungon. Për të rikthyer pyetjet e fshira, përdor `Add Examples` në TaskGUI ose opsionin `2` në TaskServer. Pyetjet e tua ruhen. Score krijon `scores.txt` pas rezultatit të parë. Task krijon `pending-scores/` vetëm kur duhet të ruajë përpjekje për ridërgim.

## Testimi

Prania e Python 3 nevojitet vetëm për provën automatike. Ndali shërbimet që përdorin portat e projektit përpara testit.

```bash
python3 tests/integration.py --logs ./test-logs
```

Prova nis katër shërbimet në procese Java dhe në dosje të përkohshme, teston lojtarët paralelë, vlerësimin, skadimin, renditjen, shkëputjet dhe rikuperimin e rezultateve. Skenari demonstrues dhe evidenca e provave gjenden te materialet e dorëzimit.
