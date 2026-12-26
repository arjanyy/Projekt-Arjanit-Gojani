# Demonstrimi i Task Battle

## 1. Vendosja e shërbimeve

Kompilo projektin në secilin laptop që do të përdorësh. Pajisjet duhet të jenë në të njëjtin rrjet. Përdor adresat IPv4 të pajisjeve ku nisen shërbimet.

| Pajisja | Prova me dy laptopë | Prova me tre laptopë |
| --- | --- | --- |
| A | Coordinator, ScoreGUI, TaskGUI | Coordinator, TaskGUI |
| B | SolverGUI | ScoreGUI |
| C | — | SolverGUI |

Nis Coordinator, ScoreGUI, TaskGUI dhe SolverGUI me radhë. Te ScoreGUI shkruaj IPv4 e pajisjes ku po niset në fushën `This computer’s IP` dhe IPv4 e A te `Coordinator IP`. Te TaskGUI vendos emrin e lojës, IPv4 e A dhe zgjidh `Find Score Server through Coordinator`. Te SolverGUI shkruaj emrin e lojtarit, lëre bosh `Server Address` dhe përdor IPv4 e A te `Coordinator Address`. Në provën lokale përdor `127.0.0.1` në vend të IPv4 të pajisjeve.

Nëse firewall-i kufizon hyrjet në rrjetin lokal, Task pranon në TCP 5000, Coordinator në TCP 6000, kurse Score në TCP 1099 dhe 1100.

## 2. Skenari i prezantimit

1. Trego diagramin dhe konsolat ku shfaqet nisja dhe regjistrimi i shërbimeve.
2. Hyr në lojë nga dy instanca të Solver me emra të ndryshëm. Trego dy sfidat e të njëjtit raund dhe kohëmatësit e pavarur.
3. Jep një përgjigje të saktë dhe një të gabuar. Lëre një sfidë të skadojë dhe krahaso rezultatet. Trego validimin te konsola e Score.
4. Përfundo lojën me të dy lojtarët. Trego renditjen që përditësohet te ScoreGUI dhe te dritarja e rezultateve e SolverGUI.
5. Hyr me një lojtar të tretë dhe mbylle dritaren gjatë lojës. Trego shkëputjen në konsolë dhe provo që lidhjet dhe lojërat e klientëve të tjerë vazhdojnë.
6. Gjatë provës në rrjet kap një pamje te pajisja pritëse dhe një pamje te pajisja e lojtarit ku shihet detyra ose rezultati. Shëno cilat shërbime u nisën në secilën pajisje.

## 3. Loja e shkurtër për prezantim

Në një dosje prove mund të përdorësh katalogun `04_Testing/Logs/Swing/tasks-demo.txt` të paketës në vend të katalogut të plotë, me emrin `tasks.txt`. Loja ka tri sfida dhe maksimumi është 45 pikë. Jep `42` për sfidën e parë, `elttab` për të dytën dhe `yes` për të tretën. Lëre sfidën e dytë të skadojë për të riprodhuar rezultatin 30/45 të Lirës. Lojtari tjetër mund të japë një përgjigje të gabuar dhe të mbyllë Solver gjatë raundit të dytë.

## 4. Evidenca e demonstrimit

Ruaj një pamje nga A ku konsola e Task tregon lidhjen me adresën e B. Në B kap Solver me sfidat dhe rezultatin final. Bashkë me pamjet shëno datën, pajisjet, adresat IPv4 dhe rolet. Te prova me tre laptopë, ruaj gjithashtu një pamje nga B ku shihet Score/RMI me rezultatin e lojtarit në C.

Pamjet dhe logjet në dosjen e testimit dokumentojnë provat lokale në një pajisje. Prova me pajisje fizike mbetet për demonstrimin LAN.
