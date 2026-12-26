# Distributed Task Battle System

Raport projekti · Arjanit Gojani dhe Eliona · Dhjetor 2026

Katër programe Java bashkëpunojnë për administrimin e sfidave, lojën me afat kohor, vlerësimin e përgjigjeve dhe renditjen. Raporti përshkruan implementimin dhe dokumenton testet lokale në konsolë dhe në Swing.

## 1. Hyrje

Në një aplikacion të shpërndarë, proceset shkëmbejnë mesazhe nëpër rrjet dhe secili proces mban gjendjen që i duhet për përgjegjësinë e vet. Në këtë projekt, administratori përgatit një katalog detyrash dhe nis lojën në Task Service. Lojtarët lidhen nga instanca të veçanta të Solver, marrin pyetjet dhe dërgojnë përgjigjet brenda afatit. Në fund shohin pikët dhe renditjen e lojës.

Loja përdor raunde me deri në dy sfida. Kategoritë e katalogut përfshijnë kthimin e një vargu mbrapsht, kontrollin e numrit të thjeshtë, renditjen e numrave, numërimin e fjalëve, palindromet dhe shprehjet aritmetike. Katalogu me 15 sfida shpërndahet me kodin te `tasks.txt`.

## 2. Qëllimi i projektit

Qëllimi është të demonstrohet një rrjedhë e plotë klient–server. Një instancë e Solver gjen adresën e Task, hap lidhjen, merr raundet, dërgon përgjigjet dhe kërkon renditjen. Task dhe Score ndajnë përkatësisht përgjegjësinë për sesionin dhe atë për vlerësimin. Coordinator lehtëson gjetjen e adresave dhe njoftimin për ngjarjet.

Tre sjellje janë vendimtare gjatë demonstrimit. Dy lojtarë duhet të luajnë paralelisht, një përgjigje e vonuar duhet të marrë zero pikë, dhe mbyllja e një Solver duhet t’i lërë sesionet e tjera funksionale. Ruajtja në disk mundëson rikthimin e renditjes pas rinisjes së shërbimit Score.

## 3. Kërkesat funksionale dhe teknike

Dokumenti [1] kërkon nisje të pavarur të shërbimeve, shkëmbim detyrash e përgjigjesh ndërmjet laptopëve, validim, renditje, lidhje paralele, trajtim të shkëputjeve dhe logje të qarta. Implementimi përmban katër pika nisjeje dhe ndërfaqe Swing për Task, Score dhe Solver. Coordinator është program konsolë.

Kërkesat teknike mbulojnë `Socket`, `ServerSocket`, multithreading, komunikim klient–server dhe arkitekturë të ndarë. Projekti përdor gjithashtu RMI për pikët, JSON për mesazhet e lojës dhe skedarë lokalë për ruajtje. Dy laptopë fizikë janë kërkesë e demonstrimit, ndërsa tre janë bonus. Provat e dokumentuara këtu u kryen në një pajisje dhe e lënë provën fizike LAN të hapur.

## 4. Teknologjitë e përdorura

JDK 17 kompilon dhe nis shërbimet me `javac` e `java`. Paketa `java.net` ofron socket-et TCP [2, 3]. Paketa `java.rmi` ofron regjistrin dhe objektin në distancë [4]. Swing paraqet katalogun, lojën dhe renditjen. `BufferedReader` dhe `BufferedWriter` lexojnë dhe shkruajnë rreshtat e protokollit.

Paketa `common` ndan modelin `Task`, portat në `Config`, protokollin në `GameConnection` e `JsonMessage`, ndërfaqen RMI dhe komponentët e pamjes. Nuk kërkohet bibliotekë Java shtesë. Python 3 përdoret vetëm nga prova e integrimit.

## 5. Arkitektura e mikroshërbimeve

Arkitektura e mikroshërbimeve ndan një sistem në shërbime me përgjegjësi të përcaktuara, të cilat njihen përmes ndërfaqeve të rrjetit dhe mund të nisen si procese të pavarura. Këtu Task zotëron katalogun dhe sesionet, Solver ndërveprimin me lojtarin, Score vlerësimin dhe renditjen, ndërsa Gateway regjistrimin dhe njoftimet.

Ndarja lejon të nisen disa Solver pa ndryshuar Task dhe të riniset Score ndërsa Task përdor ruajtjen e përkohshme. Çdo shërbim ka logun dhe pikën e vet të nisjes. Për rrjedhën e plotë nevojiten ndërfaqet përkatëse në rrjet. Me adresa të vendosura manualisht, Task dhe Solver mund ta përdorin lidhjen direkte edhe kur Coordinator mungon.

![Figura 1. Proceset, drejtimet e lidhjeve, portat dhe shpërndarja në LAN.](../03_Architecture/ArchitectureDiagram.png)

## 6. Task Service

`TaskGUI` administron sfidat me formular dhe tabelë. `TaskManager` ngarkon katalogun, cakton ID dhe ruan kategorinë, pyetjen, pikët, afatin dhe çelësin e përgjigjes. Operatori mund të shtojë, ndryshojë dhe fshijë sfida përpara nisjes. Gjatë lojës, dritarja çaktivizon redaktimin e katalogut.

`TaskGUI.startServer` krijon ID-në e lojës nga emri dhe koha, hap portën 5000 dhe regjistrohet në Coordinator nëse është konfiguruar. Për çdo lidhje, `ClientHandler` krijon një sesion me raunde dhe i kërkon Score të vlerësojë përgjigjet. Afati kontrollohet në server pas mesazhit `roundReady`. Vetëm detyrat aktive të raundit pranohen.

![Figura 2. Task Service aktiv dhe gati për lojtarë.](../04_Testing/Screenshots/01b-task-online.png)

## 7. Solver Service

Solver ofron hyrjen e lojtarit, sfidat e raundit dhe ekranin final. `SolverGUI` mund ta gjejë Task përmes Coordinator ose të lidhet me adresën e shkruar. Pranon `welcome`, `round` dhe `task`, pastaj ndërton një `QuestionCard` për çdo sfidë. Dërgon `roundReady` pasi kartat janë ndërtuar.

Çdo kartë ka kohëmatës të veçantë. Përgjigjet mund të hyjnë në radhë në çfarëdo rendi. Dërgimi përdor ID-në e kartës dhe rezultati shfaqet në kartën përkatëse. Pas `gameResult`, dritarja shfaq rezultatin, përqindjen dhe numrin e përgjigjeve të sakta, të gabuara dhe të skaduara. Solver rifreskon renditjen çdo dy sekonda duke pyetur Task.

![Figura 3. Një sfidë e saktë dhe një sfidë e skaduar në të njëjtin raund.](../04_Testing/Screenshots/14-skadimi.png)

## 8. Score Service

`ScoreImplementation` pranon `AnswerSubmission` dhe thërret `grade()`. Përgjigjja me afat të skaduar ka zero pikë. Pas heqjes së hapësirave të zakonshme dhe normalizimit të madhësisë së shkronjave gjatë krahasimit, një përgjigje e barabartë me çelësin merr pikët e sfidës. Në fund `finishAttempt` refuzon ID të përsëritura, mbledh pikët dhe ruan totalin.

Score ruan rezultatin më të lartë për çiftin lojë–lojtar. Emra që dallojnë vetëm nga shkronjat e mëdha dhe të vogla trajtohen si i njëjti lojtar. Renditja bëhet zbritëse sipas pikëve dhe alfabetike në barazim. `ScoreGUI` lexon të njëjtën gjendje të renditjes nga procesi ku jeton objekti RMI.

![Figura 4. Renditja e lojës Swing Demo me rezultatet 45 dhe 30.](../04_Testing/Screenshots/17b-renditja-me-dy-rezultate.png)

## 9. Coordinator/Gateway Service

`CoordinatorServer` dëgjon në TCP 6000. Çdo `ServiceHandler` lexon komanda nga një lidhje. `REGISTER` ruan Task, Score ose një Solver të emërtuar. `FIND` jep adresën që Coordinator sheh te socket-i i regjistrimit. `BROADCAST` u përcjell palëve të tjera njoftime `INFO`, për shembull kur fillon loja ose mbaron një lojtar.

Gateway përdor `PING` çdo 5 sekonda dhe pret `PONG`. Për një lidhje të regjistruar që hesht për 15 sekonda, handler-i regjistron timeout-in dhe heq lidhjen përkatëse. `ERROR` kthehet për komanda të panjohura ose shërbime që mungojnë. Rrjedha e sfidave e përgjigjeve vazhdon përmes lidhjes direkte Solver–Task.

```text
REGISTER SCORE
FIND TASK
FOUND 127.0.0.1
BROADCAST New game started: Swing Demo
PING
PONG
```

## 10. Komunikimi me Socket dhe ServerSocket

`ServerSocket` lidhet me portën e serverit dhe `accept()` pret klientin. Çdo pranim kthen një `Socket` për lidhjen konkrete. Klienti krijon `Socket` me IP-në dhe portën e serverit. Në rrjetin lokal përdoret IPv4 e pajisjes pritëse. `127.0.0.1` i drejtohet procesit në të njëjtën pajisje [2, 3].

```java
// taskservice/TaskGUI.java, brenda acceptPlayers
Socket client = server.accept();
connectedClients.add(client);
new Thread(() -> handlePlayer(client, gameId, scoreServerAddress)).start();

// solverservice/SolverGUI.java, brenda connectToServer
socket = new Socket(address, Config.TASK_PORT);
GameConnection connection = new GameConnection(socket);
connection.send("join", Map.of("player", playerName));
```

`GameConnection` mbështjell `getInputStream()` me `InputStreamReader` dhe `BufferedReader`. `getOutputStream()` mbështillet me `OutputStreamWriter` dhe `BufferedWriter`. Të dy drejtimet përdorin UTF-8. `newLine()` dhe `flush()` bëjnë të lexueshëm menjëherë një objekt të plotë me `readLine()`. Fundi i stream-it sinjalizon mbylljen.

```java
// common/GameConnection.java
output.write(new JsonMessage(type, fields).encode());
output.newLine();
output.flush();
```

Porta TCP 5000 transporton JSON mes Task dhe Solver. Porta TCP 6000 përdor komanda tekstuale me një komandë për rresht. Task kërkon objektin Score në portën TCP 1099 dhe thërret metodat në portën TCP 1100.

## 11. Multithreading dhe sinkronizimi

Task ndan pranimin e lidhjeve nga trajtimi i secilit `ClientHandler`. Coordinator krijon një thread për çdo `ServiceHandler` dhe një tjetër për heartbeat. Një socket që pret përgjigje bllokon vetëm thread-in e vet. Kur lojtari shkëputet, `finally` heq emrin nga lista e lojtarëve aktivë dhe GUI-ja përditësohet në EDT.

Te Task, `connectedClients` përdor `ConcurrentHashMap.newKeySet()`. Regjistrimi dhe heqja e emrave të lojtarëve kalojnë përmes metodave `synchronized`, prandaj dy kërkesa konkurruese për të njëjtin emër nuk mund të fitojnë të dyja. Te Score, `saveScore` sinkronizon leximin e totalit të mëparshëm, krahasimin dhe ruajtjen.

```java
// solverservice/SolverGUI.java
BlockingQueue<QuestionCard> answers = new LinkedBlockingQueue<>();
// Pas shfaqjes së kartave, thread-i i rrjetit merr kartën e radhës.
QuestionCard card = answers.take();
connection.sendAnswer(card.getTask().getId(), card.getAnswer());
```

`QuestionCard` thërret `SwingUtilities.invokeLater` nga kohëmatësi dhe dërgon kartën në radhë me `answers.offer(this)`. Ndryshimi i `submitted` dhe i komponentëve bëhet në Event Dispatch Thread. Kjo seri veprimesh shmang dërgimin e dyfishtë kur klikimi dhe skadimi ndodhin afër njëri-tjetrit. Solver kryen leximin bllokues të socket-it jashtë EDT [5].

## 12. Java RMI

`ScoreServer.start` cakton `java.rmi.server.hostname` te IP-ja ku duhet të arrihet objekti, krijon regjistrin në 1099 dhe publikon emrin `ScoreService`. `ScoreImplementation` eksportohet në 1100. Adresa e publikuar duhet të jetë IPv4 e laptopit me Score kur Task ekzekutohet në një pajisje tjetër.

```java
// taskservice/ScoreDelivery.java
return (ScoreInterface) LocateRegistry.getRegistry(host, Config.RMI_REGISTRY_PORT)
        .lookup(Config.SCORE_SERVICE_NAME);
```

`getRegistry` prodhon referencën e regjistrit. `lookup` kërkon objektin në distancë [4]. Kontrata `ScoreInterface` shtrin `Remote` dhe deklaron `RemoteException`. Operacionet kryesore janë `gradeAnswer`, `finishAttempt` dhe `getLeaderboard`. Modelet `AnswerSubmission` e `AnswerResult` serializohen ndërmjet dy JVM-ve.

## 13. Formati JSON i mesazheve

Çdo objekt i protokollit të lojës ka fushën `type`. `JsonMessage` kodon objektet e sheshta që përdor aplikacioni. RFC 8259 përshkruan sintaksën dhe formatin bazë JSON [6], ndërsa projekti shton rregullin e kufirit të mesazhit me rresht të ri.

```json
{"type":"join","player":"Lira"}
{"type":"welcome","taskCount":3}
{"type":"round","count":2}
{"type":"task","id":1,"category":"Arithmetic",
 "content":"What is 6 * 7?","points":10,"timeLimit":20}
{"type":"roundReady"}
{"type":"answer","id":1,"answer":"42"}
{"type":"answerResult","id":1,"message":"Correct! +10 points.","points":10}
```

Objekti `task` është ndarë vizualisht në shembull. Në lidhjen TCP dërgohet i plotë në një rresht. Çelësi i përgjigjes mbetet në Task dhe kalohet te Score përmes RMI. `timeout` shënon një sfidë të skaduar. `gameResult` kthen totalin, renditjen dhe ID-në e lojës. `board` kërkon renditjen dhe `error` raporton problem protokolli.

## 14. Ruajtja e të dhënave

`tasks.txt` ruhet në dosjen e Task dhe përmban rreshta me format `id|kategoria|pyetja|pikët|sekondat|përgjigjja`. `scores.txt` ruhet në dosjen e Score dhe përdor `gameId|lojtari|pikët`. Kur ndryshon rezultati më i mirë, Score shkruan një skedar të përkohshëm dhe zëvendëson versionin e mëparshëm. Gjatë rinisjes ngarkon renditjet e ruajtura. ID-të e lojërave të hequra ruhen për të refuzuar dërgesat e vonuara.

`pending-scores/` i takon Task. Kur `finishAttempt` dështon pas një loje të përfunduar, Task jep totalin e përkohshëm dhe ruan përgjigjet për ridërgim. Një detyrë e planifikuar skanon dosjen dhe fshin hyrjen kur Score e ka pranuar. Politika e rezultatit më të lartë e mban renditjen të njëjtë në rast ridërgimi të një rezultati identik.

![Figura 5. Përmbajtja e scores.txt e krijuar në provën Swing.](../04_Testing/Screenshots/18-ruajtja.png)

## 15. Gabimet dhe shkëputjet

Task kthen mesazhe gabimi për emra të pavlefshëm, emra tashmë aktivë dhe lloje mesazhesh të papritura. `setSoTimeout` kufizon pritjen e leximeve. Një lidhje e mbyllur çon në pastrimin e sesionit dhe lirimin e emrit. ClientHandler i përket vetëm socket-it të lojtarit që u mbyll.

Kur RMI dështon gjatë pikëzimit, Task mund të japë vlerësim të përkohshëm dhe të ruajë përpjekjen e plotë për riprovim. Kur mungon Coordinator dhe proceset e dinë paraprakisht adresën e njëri-tjetrit, mund të përdorin konfigurim direkt. Logjet tregojnë nisjen, kërkimin dhe regjistrimin, detyrat, vlerësimin, ruajtjen dhe arsyen e shkëputjes.

Në konfigurimin e projektit adresat dhe portat janë menduar për LAN. Demonstrimi përdor rrjetin e përbashkët të pajisjeve dhe nuk kërkon ekspozim të porteve në internet.

## 16. Ndërfaqja grafike

TaskGUI paraqet formularin për shtim, tabelën e katalogut, kontrollin e serverit dhe listën e lojtarëve aktivë. Dialogu `Create a game` pranon emrin e lojës dhe adresat e shërbimeve. `ScoreGUI` paraqet statusin e RMI, filtrin sipas lojës dhe tabelën e renditjes. `SolverGUI` paraqet hyrjen, kartat e raundit, kohëmatësit dhe rezultatin final.

Pamjet e testimit tregojnë që redaktimi i sfidave ndryshon si tabelën, ashtu edhe `tasks.txt`. Pas nisjes së lojës, pamja e Task tregon sesionet e lidhura. Në dritaren e rezultatit, renditja ndryshon edhe pasi lojtari ka përfunduar raundet e veta.

![Figura 6. Rezultati final i Lirës me 30 nga 45 pikë.](../04_Testing/Screenshots/16-rezultati-final.png)

## 17. Testimi i sistemit

Prova automatike me JDK 17 nisi katër shërbimet në JVM të veçanta me `127.0.0.1`. Ajo kontrolloi shkëmbimin TCP/RMI, JSON me karaktere Unicode, dy lojtarë paralelë, bllokimin e emrit dublikatë, përgjigjet e sakta, të gabuara dhe të vonuara, ruajtjen e rezultatit më të mirë, shkëputjen dhe rikthimin e Score. Arta doli me 215 pikë dhe Beni me 185 në këtë provë. Pas ristartimit, Score përpunoi edhe rezultatin e ruajtur për Dritën.

Një provë më vete përdori dritaret reale të Swing në ekran virtual. U shtua, ndryshua dhe fshi një sfidë provë. Lira dhe Blerimi luajtën paralelisht. Blerimi u shkëput dhe Lira përfundoi me 30 pikë. Arta luajti më pas dhe përfundoi me 45. `scores.txt` u kontrollua për të dy rezultatet. Pamjet dhe logjet dokumentojnë të dy testet lokale.

Prova në dy laptopë fizikë mbetet të kryhet. Gjatë demonstrimit, një pamje nga secila pajisje mund të tregojë IP-në e rrjetit, dërgimin e detyrës dhe marrjen e rezultatit. Prova në tre pajisje është bonus.

## 18. Udhëzimet për ekzekutim

Nga dosja ku gjendet `tasks.txt`, përdor JDK 17 dhe kompilimin më poshtë.

```bash
javac --release 17 -encoding UTF-8 common/*.java coordinator/*.java scoreservice/*.java taskservice/*.java solverservice/*.java
java coordinator.CoordinatorServer
java scoreservice.ScoreGUI
java taskservice.TaskGUI
java solverservice.SolverGUI
```

Ekzekuto çdo komandë `java` në terminal të veçantë, sipas radhës së paraqitur. Lokalisht vendos `127.0.0.1`. Në dy laptopë, A mban Coordinator, Task dhe Score, ndërsa B nis Solver. Me tre laptopë, A mban Coordinator dhe Task, B mban Score dhe C nis Solver.

Te ScoreGUI vendos IPv4 e laptopit të Score si adresë të objektit dhe IPv4 e A si Coordinator. Te TaskGUI zgjidh kërkimin automatik të Score përmes Coordinator. Te SolverGUI lëre bosh adresën direkte dhe shkruaj IPv4 e A. Nëse firewall-i kufizon lidhjet, portat hyrëse të nevojshme janë 5000 te Task, 6000 te Coordinator dhe 1099 e 1100 te Score.

## 19. Përfundimi

Projekti demonstron si bashkëpunojnë katër shërbime Java për të dërguar sfida, pranuar përgjigje dhe mbajtur një renditje. TCP shërben për lojën dhe regjistrimin. RMI përdoret për vlerësimin dhe rezultatin. Ndarja e sesioneve në threads lejon që një klient i shkëputur të mos ndalojë klientët e tjerë.

Provat lokale verifikuan rrjedhën deri te përfundimi, ruajtjen në disk dhe riprovimin pas rikthimit të Score. Hapi demonstrues në pajisje fizike është të përsëritet rrjedha me adresat e LAN-it dhe të regjistrohen pamjet për kërkesën e rrjetit.

## 20. Referencat

[1] Project Requirements.pdf. Dokumenti i detyrës dhe lista e materialeve për dorëzim.

[2] Oracle. Java SE 17 API, Socket.  
https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/net/Socket.html

[3] Oracle. Java SE 17 API, ServerSocket.  
https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/net/ServerSocket.html

[4] Oracle. Java SE 17 API, LocateRegistry.  
https://docs.oracle.com/en/java/javase/17/docs/api/java.rmi/java/rmi/registry/LocateRegistry.html

[5] Oracle. Concurrency in Swing, The Event Dispatch Thread.  
https://docs.oracle.com/javase/tutorial/uiswing/concurrency/dispatch.html

[6] IETF. RFC 8259, The JavaScript Object Notation (JSON) Data Interchange Format.  
https://www.rfc-editor.org/rfc/rfc8259
