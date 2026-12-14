"""Owned two-client World Boss regression. Standard library only; requires separate QA probes."""
from pathlib import Path
import argparse
import json
import re
import shutil
import sys
import time
import uuid

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "smoke"))
from worldboss_rehearsal import load, verify_owner, Rcon
from worldboss_process import WindowsProcess, validate_identity


def finish_run(command, read_state, result, output, names, started):
    errors = []
    try:
        try:
            result["last_state"] = read_state()
        except Exception as failure:
            errors.append("state:" + type(failure).__name__)
    finally:
        if started:
            for text in [*("stopbattle " + name for name in names), "cr worldboss stop"]:
                try:
                    command(text)
                except Exception as failure:
                    errors.append(text + ":" + type(failure).__name__)
        result["cleanup_errors"] = list(errors)
        try:
            output.write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
        except Exception as failure:
            errors.append("evidence:" + type(failure).__name__)
    return errors


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--proof", type=Path, required=True, help="Owned fixture with rig-path.txt and clients.json")
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--moves", nargs=2, default=["icebeam", "freezedry"])
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=False)
    clients = json.loads((args.proof / "clients.json").read_text())
    assert len(clients) == 2 and all(re.fullmatch(r"[A-Za-z0-9_]{1,16}", c["name"]) for c in clients)
    assert all(re.fullmatch(r"[a-z0-9]{1,32}", move) for move in args.moves)
    rig, owner, props = load(Path((args.proof / "rig-path.txt").read_text().strip()))
    verify_owner(owner)
    assert owner["game_port"] == 25741 and owner["rcon_port"] == 25742
    for c in clients:
        process = json.loads((Path(c["root"]) / "client-process.json").read_text())
        assert process["pid"] == c["pid"]
        with WindowsProcess(process["pid"]) as handle:
            validate_identity(process, handle.identity())
    result = {}
    with Rcon("127.0.0.1", 25742, props["rcon.password"]) as remote:
        def command(text):
            reply = remote.command(text)
            with (args.output / "commands.jsonl").open("a", encoding="utf-8") as log:
                log.write(json.dumps({"command": text, "reply": reply}) + "\n")
            assert not any(x in reply for x in ["Unknown or incomplete command", "Incorrect argument", "An unexpected error"]), reply
            return reply

        def state():
            reply = command("voicepackqa state")
            assert reply.startswith("VOICE_QA_STATE "), reply
            return json.loads(reply.removeprefix("VOICE_QA_STATE "))

        def until(predicate, timeout):
            deadline = time.monotonic() + timeout
            while time.monotonic() < deadline:
                current = state()
                if predicate(current):
                    return current
                time.sleep(.15)
            raise AssertionError("Native state deadline: " + json.dumps(current))

        def capture(label):
            name = label + "-" + uuid.uuid4().hex + ".png"
            for c in clients:
                (Path(c["capture"]) / "request.txt").write_text(name)
            views = []
            for c in clients:
                folder = Path(c["capture"])
                deadline = time.monotonic() + 20
                while time.monotonic() < deadline:
                    try:
                        png = folder / "screenshots" / name
                        meta = json.loads((folder / (name + ".camera.json")).read_text())
                        with png.open("rb") as image:
                            image.seek(-12, 2)
                            if image.read() != bytes.fromhex("0000000049454e44ae426082"):
                                continue
                        target = c["name"] + "-" + name
                        shutil.copy2(png, args.output / target)
                        entities = folder / (name + ".entities.json")
                        if not entities.exists():
                            time.sleep(.05)
                            continue
                        meta["entities"] = json.loads(entities.read_text())
                        meta["image"] = target
                        views.append(meta)
                        break
                    except (OSError, ValueError):
                        time.sleep(.05)
                else:
                    raise AssertionError("Native capture deadline: " + label)
            return views

        assert "No World Boss is active." in command("cr worldboss status")
        started = False
        try:
            for i, c in enumerate(clients):
                command("gamemode adventure " + c["name"])
                command("execute in cobbleraids:world_boss_realm run tp " + c["name"] + " " + str(1018.5 + i * 12) + " 128 1060.5 180 -8")
                (Path(c["capture"]) / "camera-control.txt").write_text("close:" + str(time.time_ns()))
            started = True  # A lost reply can still follow a committed start.
            assert "TEST preparation queued" in command("cr worldboss test start")
            until(lambda s: s["active"] and s["testMode"], 20)
            for c in clients:
                command("execute as " + c["name"] + " run cr worldboss resume")
            before = until(lambda s: len(s["duels"]) == 2 and all(d.get("mustChoose") for d in s["duels"]), 80)
            result["before"] = before
            assert before["current"] == before["max"] > 1
            assert len({d["battle"] for d in before["duels"]}) == len({d["encounter"] for d in before["duels"]}) == 2
            result["before_views"] = capture("shared-before")
            assert all(v["nativeBattle"] and sum(e["hiddenDuelDraw"] for e in v["entities"]) >= 2 for v in result["before_views"])
            current = before
            for i, c in enumerate(clients):
                reply = command("voicepackqa move " + c["name"] + " " + args.moves[i])
                assert reply.startswith("VOICE_QA_MOVE "), reply
                result["choice_" + str(i)] = reply
                old_health = current["current"]
                current = until(lambda s: s["current"] < old_health, 12)
                result["damage_" + str(i)] = current
                assert abs(sum(current["contributions"].values()) - (current["max"] - current["current"])) < .01
            assert len(current["contributions"]) == 2
            result["damage_views"] = capture("shared-damage")
            command("execute as " + clients[0]["name"] + " run cr worldboss pause")
            command("stopbattle " + clients[0]["name"])
            began = time.monotonic()
            result["one_stopped"] = until(lambda s: len(s["duels"]) == 1, 12)
            result["cleanup_seconds"] = time.monotonic() - began
            assert result["one_stopped"]["duels"][0]["battle"] == result["choice_1"].split()[1]
            result["one_stopped_views"] = capture("shared-one-stopped")
            assert not result["one_stopped_views"][0]["nativeBattle"] and result["one_stopped_views"][1]["nativeBattle"]
            command("execute as " + clients[0]["name"] + " run cr worldboss resume")
            result["rejoined"] = until(lambda s: len(s["duels"]) == 2 and all("battle" in d for d in s["duels"]), 45)
            assert result["rejoined"]["max"] == before["max"]
            assert result["rejoined"]["current"] == result["one_stopped"]["current"]
            old_encounters = {d["encounter"] for d in before["duels"]}
            assert len({d["encounter"] for d in result["rejoined"]["duels"]} - old_encounters) == 1
            time.sleep(.3)
            result["rejoined_views"] = capture("shared-rejoined")
            assert all(v["nativeBattle"] and sum(e["hiddenDuelDraw"] for e in v["entities"]) == 2 for v in result["rejoined_views"])
            command("cr worldboss stop")
            result["closed"] = until(lambda s: not s["active"] and not s["duels"], 12)
            time.sleep(1)
            result["closed_views"] = capture("shared-closed")
            assert all(not v["nativeBattle"] and v["playerLifecycle"]["alive"] for v in result["closed_views"])
            result["pass"] = True
        finally:
            already_failed = sys.exc_info()[0] is not None
            errors = finish_run(command, state, result, args.output / "result.json", [c["name"] for c in clients], started)
            if errors and not already_failed:
                raise AssertionError("Native fixture cleanup/evidence failed: " + ", ".join(errors))
        print("NATIVE_SHARED_HEALTH_PASS cleanup_seconds=" + str(result["cleanup_seconds"]))


if __name__ == "__main__":
    main()
