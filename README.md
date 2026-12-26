# Projekt Arjanit Gojani

**Distributed Task Battle System** është një lojë në rrjet ku disa lojtarë garojnë duke zgjidhur sfida nga programimi, matematika dhe logjika. Organizatori mund të shtojë pyetje, të caktojë afatin dhe të vendosë sa pikë vlen secila përgjigje e saktë. Lojtarët e shohin renditjen në kohë reale.

Katalogu aktual përmban **15 sfida në 8 raunde**, me deri në **210 pikë**. Çdo sfidë zgjat nga 20 deri në 45 sekonda.

![Lojtarët dhe renditja gjatë lojës](04_Testing/Screenshots/20-loja-vazhdon-renditja-live.png)

## Si funksionon

Katër programe Java mund të ekzekutohen në të njëjtin kompjuter ose në pajisje të ndryshme brenda një rrjeti lokal.

| Programi | Roli |
| --- | --- |
| Coordinator | Regjistron shërbimet dhe ndihmon klientët t’i gjejnë ato. |
| Task | Administron pyetjet dhe u shërben disa lojtarëve njëkohësisht përmes lidhjeve TCP. |
| Solver | Shfaq pyetjet dhe kohën e mbetur, pastaj dërgon përgjigjet. |
| Score | Vlerëson përgjigjet përmes Java RMI, ruan pikët dhe përditëson renditjen. |

## Si ta nisësh

Instalo JDK 17 ose më të ri. Nga dosja kryesore e projektit ekzekuto këto komanda në Bash.

```bash
cd 01_SourceCode
javac --release 17 -encoding UTF-8 -d build common/*.java coordinator/*.java scoreservice/*.java taskservice/*.java solverservice/*.java
cp common/logo.png build/common/
```

Hap katër terminale në dosjen `01_SourceCode` dhe nis nga një program në secilin, sipas radhës.

```bash
java -cp build coordinator.CoordinatorServer
java -cp build scoreservice.ScoreGUI
java -cp build taskservice.TaskGUI
java -cp build solverservice.SolverGUI
```

Për provën lokale përdor adresën `127.0.0.1`. Kliko **Start Leaderboard** te Score, **Start Server** te Task dhe **Join Game** te Solver. Hap një dritare të re të Solver për çdo lojtar tjetër.

## Dokumentacioni

- [Kodi, konfigurimi në LAN dhe testet automatike](01_SourceCode/)
- [Raporti i projektit](02_ProjectReport/ProjectReport.pdf) dhe [diagrami i arkitekturës](03_Architecture/ArchitectureDiagram.pdf)
- [Pamjet e lojës dhe rezultatet e testimit lokal](04_Testing/)
- [Prezantimi](05_Presentation/DistributedTaskBattle_Presentation.pdf) dhe [udhëzimet për demonstrim](05_Presentation/Demo.md)

**Autorët** janë Arjanit Gojani dhe Eliona.
