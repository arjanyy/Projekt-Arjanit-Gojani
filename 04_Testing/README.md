# Evidenca e testimit

Më 11 dhjetor 2026 u ekzekutua prova automatike me katër JVM dhe një provë me dritare Java Swing në ekran virtual. Të dyja përdorën `127.0.0.1` në një pajisje. Pamjet e dritareve vijnë nga aplikacioni gjatë testit. Pamjet e konsolës paraqesin fragmente të logjeve dhe skedarit që krijoi aplikacioni. Regjistrat e plotë janë në [Logs/Integration](Logs/Integration/) dhe [Logs/Swing](Logs/Swing/).

| Nr. | Skenari | Evidenca |
| ---: | --- | --- |
| 1 | Nisja e Task Service | [Dritarja](Screenshots/01-task-aktivizimi.png), [serveri online](Screenshots/01b-task-online.png) |
| 2 | Nisja e Score Service | [RMI online](Screenshots/02-score-aktiv.png) |
| 3 | Nisja e Gateway | [Konsola 6000](Screenshots/03-gateway.png) |
| 4 | Nisja e Solver | [Ekrani i hyrjes](Screenshots/04-solver-aktivizimi.png) |
| 5 | Regjistrimi i shërbimeve | [Regjistri](Screenshots/05-regjistrimi.png) |
| 6 | Krijimi i lojës | [Dialogu](Screenshots/06-krijimi-lojes.png) |
| 7 | Shtimi i detyrës | [Sfida Demo CRUD](Screenshots/07-shtimi.png) |
| 8 | Ndryshimi dhe fshirja | [Ndryshimi](Screenshots/08a-ndryshimi.png), [fshirja](Screenshots/08b-fshirja.png) |
| 9 | Lidhja e lojtarëve | [Task me dy lojtarë aktivë](Screenshots/09-lidhja-e-lojtareve.png) |
| 10 | Loja paralele | [Dy dritare Solver](Screenshots/10-lojtare-paralele.png) |
| 11 | Dërgimi dhe pranimi i detyrave | [Fragmentet nga të dy anët](Screenshots/11-shkembimi.png) |
| 12 | Përgjigjja e saktë | [Lira merr 10 pikë](Screenshots/12-pergjigje-e-sakte.png) |
| 13 | Përgjigjja e gabuar | [Blerimi merr 0 pikë](Screenshots/13-pergjigje-e-gabuar.png) |
| 14 | Skadimi | [Koha 0 dhe rezultati 0](Screenshots/14-skadimi.png) |
| 15 | Llogaritja e pikëve | [Logu i Score](Screenshots/15-piket.png) |
| 16 | Rezultati përfundimtar | [Lira 30 nga 45](Screenshots/16-rezultati-final.png) |
| 17 | Renditja | [Pas Lirës](Screenshots/17-renditja.png), [pas Artës](Screenshots/17b-renditja-me-dy-rezultate.png) |
| 18 | Ruajtja e rezultateve | [Pamja e skedarit](Screenshots/18-ruajtja.png), [scores.txt](Logs/Swing/scores.txt) |
| 19 | Shkëputja e një klienti | [Task me Lirën ende aktive](Screenshots/19-shkeputja.png), [logu](Logs/Swing/task.log) |
| 20 | Loja vazhdon | [Rezultati i Lirës dhe renditja e përditësuar](Screenshots/20-loja-vazhdon-renditja-live.png) |
| 21 | Mesazhet e konsolës | [Nisja, shkëputja dhe fundi](Screenshots/21-konsola.png) |
| 22 | Komunikim mes dy laptopëve fizikë | Në pritje të provës LAN |
| 23 | Komunikim mes tre laptopëve fizikë | Në pritje të provës LAN, bonus |

Prova automatike konfirmoi gjithashtu trajtimin e emrave të përsëritur, Unicode, ruajtjen e rezultatit më të mirë dhe ridërgimin kur Score u rinis. Komanda për ta përsëritur nga dosja e kodit është `python3 tests/integration.py --logs ./test-logs`.
