"""Run the four services in separate JVMs and verify gameplay over TCP and RMI."""
import argparse
import json
from pathlib import Path
import shutil
import socket
import struct
import subprocess
import tempfile
import time

ROOT = Path(__file__).resolve().parents[1]
HOST = "127.0.0.1"
POINTS = [20, 15, 10, 20, 15, 10, 15, 20, 15, 10, 10, 15, 10, 10, 15]
CORRECT = {
    1: "22", 2: "1", 3: "32", 4: "O(log n)", 5: "10", 6: "12", 7: "extends",
    8: "36", 9: "SELECT", 10: "elttab", 11: "yes", 12: "-2, 1, 5, 7",
    13: "6", 14: "yes", 15: "14", 16: 'Përgjigjja "po" \\',
}


def wait_for(predicate, description, timeout=12):
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        if value := predicate():
            return value
        time.sleep(0.05)
    raise AssertionError(f"Timed out waiting for {description}")


class Run:
    def __init__(self, folder):
        self.folder = folder
        self.classes = folder / "classes"
        self.classes.mkdir()
        self.task = folder / "task"
        self.task.mkdir()
        self.score = folder / "score"
        self.score.mkdir()
        self.processes = {}

    def start(self, label, main, directory, input_text=""):
        log = self.folder / (label + ".log")
        with log.open("w", encoding="utf-8") as output:
            process = subprocess.Popen(
                ["java", "-cp", str(self.classes), main],
                stdin=subprocess.PIPE, stdout=output, stderr=subprocess.STDOUT,
                cwd=directory, text=True, encoding="utf-8",
            )
        self.processes[label] = process
        if input_text:
            self.feed(label, input_text)

    def feed(self, label, text):
        stream = self.processes[label].stdin
        stream.write(text)
        stream.flush()

    def log(self, label):
        return (self.folder / (label + ".log")).read_text(encoding="utf-8")

    def wait_log(self, label, text, timeout=12):
        return wait_for(lambda: text in self.log(label), f"{text!r} in {label}", timeout)

    def stop(self, label):
        process = self.processes[label]
        if process.poll() is None:
            process.terminate()
            try:
                process.wait(timeout=3)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait(timeout=3)
        process.stdin.close()


def answers(overrides=None):
    entries = CORRECT | (overrides or {})
    return "".join(f"{identifier} {answer}\n" for identifier, answer in entries.items() if answer is not None)


def game_request(message):
    with socket.create_connection((HOST, 5000), timeout=3) as client:
        with client.makefile("rb") as incoming:
            send(client, message)
            return json.loads(incoming.readline())


def send(client, message):
    client.sendall(json.dumps(message, ensure_ascii=True).encode("ascii") + b"\n")


def board(game):
    response = game_request({"type": "board", "gameId": game})
    assert response["type"] == "leaderboard", response
    return response["message"]


def coordinator_request(text):
    with socket.create_connection((HOST, 6000), timeout=3) as client:
        client.sendall((text + "\n").encode("utf-8"))
        with client.makefile("rb") as stream:
            return stream.readline().decode("utf-8").strip()


def launch_player(run, label, player):
    run.start(label, "solverservice.SolverClient", run.folder, f"{HOST}\n{player}\n")
    run.wait_log(label, "Received task ID: 1")


def check_default_game(run):
    # Start with no file and no manual "Load default tasks" menu selection.
    run.start("defaults", "taskservice.TaskServer", run.task, f"4\n\n{HOST}\n")
    run.wait_log("defaults", "Waiting for players...")
    catalog = (ROOT / "tasks.txt").read_text(encoding="utf-8").splitlines()
    assert (run.task / "tasks.txt").read_text(encoding="utf-8").splitlines() == catalog
    assert len(catalog) == len(POINTS)

    run.start("perfect", "solverservice.SolverClient", run.folder,
              f"\n{HOST}\nPerfect\n" + answers({16: None}))
    run.wait_log("perfect", "Total points: 210")
    log = run.log("perfect")
    assert log.count("Received task ID:") == 15 and log.count("========== ROUND ") == 8
    for identifier, points in enumerate(POINTS, start=1):
        assert f"Task {identifier}: Correct! +{points} points." in log
    run.stop("defaults")


def run_checks(run):
    source = [str(file) for package in ("common", "coordinator", "scoreservice", "taskservice", "solverservice")
              for file in (ROOT / package).glob("*.java")]
    subprocess.run(["javac", "-encoding", "UTF-8", "-d", str(run.classes), *source], check=True)
    run.start("coordinator", "coordinator.CoordinatorServer", run.folder)
    run.wait_log("coordinator", "Listening on port 6000")
    assert coordinator_request("FIND SCORE").startswith("ERROR")
    assert coordinator_request("BROADCAST hello").startswith("ERROR")

    run.start("score", "scoreservice.ScoreServer", run.score, f"{HOST}\n{HOST}\n")
    run.wait_log("score", "Registered as SCORE")
    check_default_game(run)

    # Restore the missing SQL question twice while retaining a custom challenge.
    catalog = (ROOT / "tasks.txt").read_text(encoding="utf-8").splitlines()
    catalog.append('16|Unicode|Shkruaj "po" me shenjën \\ në fund.|5|2|' + CORRECT[16])
    task_file = run.task / "tasks.txt"
    task_file.write_text("\n".join(line for line in catalog if not line.startswith("9|")) + "\n",
                         encoding="utf-8")
    run.start("task", "taskservice.TaskServer", run.task, f"2\n2\n4\n{HOST}\n")
    run.wait_log("task", "Registered as TASK")
    run.wait_log("score", "New game started")
    assert coordinator_request("FIND TASK") == f"FOUND {HOST}"
    assert task_file.read_text(encoding="utf-8").splitlines() == catalog

    with socket.create_connection((HOST, 5000), timeout=3) as client:
        with client.makefile("rb") as stream:
            send(client, {"type": "join", "player": "Drops early"})
            assert json.loads(stream.readline())["type"] == "welcome"
    run.wait_log("task", "Player disconnected")

    launch_player(run, "arta", "Arta")
    launch_player(run, "beni", "Beni")
    duplicate = game_request({"type": "join", "player": "ARTA"})
    assert duplicate["type"] == "error" and "already in use" in duplicate["message"]
    with socket.create_connection((HOST, 5000), timeout=3) as client:
        client.sendall(b'{"type":"join",}\n')
        with client.makefile("rb") as stream:
            assert json.loads(stream.readline())["type"] == "error"

    run.feed("arta", answers())
    run.feed("beni", answers({10: "wrong", 12: "wrong", 16: None}))
    run.wait_log("arta", "Total points: 215")
    run.wait_log("beni", "Total points: 185")
    run.wait_log("score", "Task 10 | Incorrect!")
    run.wait_log("score", "Task 16 | Time expired!")
    run.wait_log("score", "Task 16 | Correct!")
    run.wait_log("score", "Scoreboard updated")
    run.wait_log("coordinator", "Beni finished with 185 points.")
    run.wait_log("coordinator", "SOLVER-Beni disconnected")

    rows = (run.score / "scores.txt").read_text(encoding="utf-8").splitlines()
    game = next(row.split("|")[0] for row in rows if "|Arta|215" in row)
    ranking = board(game)
    assert "1. Arta - 215 points" in ranking and "2. Beni - 185 points" in ranking

    launch_player(run, "arta-again", "arta")
    run.feed("arta-again", answers({10: "wrong"}))
    run.wait_log("arta-again", "Total points: 205")
    run.wait_log("score", "Best score retained")
    assert "1. Arta - 215 points" in board(game)

    run.stop("score")
    run.wait_log("coordinator", "SCORE disconnected")
    launch_player(run, "offline", "Drita")
    run.feed("offline", answers())
    run.wait_log("offline", "Score queued")
    assert list((run.task / "pending-scores").glob("*.answers"))

    legacy = run.task / "pending-scores" / "legacy.pending"
    with legacy.open("wb") as file:
        for value in (HOST, "Legacy Game", "Legacy Player"):
            encoded = value.encode("ascii")
            file.write(struct.pack(">H", len(encoded)) + encoded)
        file.write(struct.pack(">i", 42))

    run.start("score-restarted", "scoreservice.ScoreServer", run.score, f"{HOST}\n{HOST}\n")
    run.wait_log("score-restarted", "Registered as SCORE")
    run.wait_log("task", "Pending score delivered for Drita", timeout=20)
    run.wait_log("score-restarted", "Legacy Player", timeout=20)
    assert "2. Drita - 215 points" in board(game)
    assert "3. Beni - 185 points" in board(game)
    wait_for(lambda: not list((run.task / "pending-scores").iterdir()), "pending files cleared")

    with socket.create_connection((HOST, 6000), timeout=3) as client:
        client.sendall(b"REGISTER SOLVER Silent\n")
        with client.makefile("rb") as stream:
            assert stream.readline().startswith(b"OK Registered")
            run.wait_log("coordinator", "SOLVER-Silent is not responding (no PONG)", timeout=18)
            assert coordinator_request("FIND TASK") == f"FOUND {HOST}"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--logs", type=Path, help="copy console evidence to this directory")
    args = parser.parse_args()
    with tempfile.TemporaryDirectory(prefix="taskbattle-test-") as folder:
        run = Run(Path(folder))
        try:
            run_checks(run)
            print("PASS: four JVMs, JSON, correct/wrong/late answers, concurrent players, RMI,"
                  " leaderboard, disconnects, heartbeats and retry.")
        except Exception:
            for label in run.processes:
                print(f"--- {label} ---\n{run.log(label)}")
            raise
        finally:
            for label in reversed(run.processes):
                run.stop(label)
            if args.logs:
                args.logs.mkdir(parents=True, exist_ok=True)
                for log in run.folder.glob("*.log"):
                    shutil.copyfile(log, args.logs / log.name)


if __name__ == "__main__":
    main()
