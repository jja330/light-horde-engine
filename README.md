# Light Horde engine add-on (beta)

An optional extra for the Project Zomboid mod **Light Horde** (Build 42.23, Windows). It makes the game and the server started with the Host button use less memory. It works with or without the Workshop mod.

## What it does
- Animations hold millions of positions, turns and scales, and most of them repeat. Equal values are stored once.
- The Host button's server starts small and grows as needed, instead of taking its whole memory limit at once.
- The game and that server run with leaner Java memory options.

No game file is replaced: a few instructions are changed in memory while the game loads. If the game was updated and a part no longer looks as expected, that part switches itself off.

## Measured
One PC, one run each, 100 mods, hosted server, about 1000 zombies:

| memory really in use | before | after |
|---|---|---|
| server | 1481 MB | 859 MB |
| game | 1825 MB | 1221 MB |

The frame rate stayed about the same. In an earlier run with similar memory options the slowest frames got a little slower (71 to 81 ms). Your numbers will differ.

## Install
1. Close the game. Download this page with **Code > Download ZIP** and unpack it.
2. Run `install.bat`. It finds the game through Steam, copies `LightHordeEngine.jar` next to it and adds start options to `ProjectZomboid64.json` (a copy of the original is kept beside it).
3. After a game update or "Verify integrity of game files", run it again.

If the game is not found: `powershell -ExecutionPolicy Bypass -File install.ps1 -Game "X:\...\steamapps\common\ProjectZomboid"`

**Remove:** run `uninstall.bat`, or use "Verify integrity of game files" in Steam.

## Please know
- Beta. Tested on one PC only: installed with this installer and started through Steam with 211 mods up to the main menu; the memory numbers above come from runs that started the game's Java directly. Back up your save first.
- **If you installed the first version (December 27, 2026): with it the game closed right after starting.** Run the new `install.bat` over it, or `uninstall.bat`.
- The version line on the main menu counts the added file (`classpath=`). That is the game telling you an extra file is loaded.
- Windows only. Dedicated servers are not covered.
- This is a program that runs inside the game, so check it before you trust it: the whole source is in `src`, and `build.py` builds the jar.

---

# 한국어
**Light Horde** 모드의 선택 추가 파일입니다. (빌드 42.23 · 윈도우 · 베타) 게임과 '호스트' 버튼으로 여는 서버가 메모리를 덜 쓰게 합니다. 게임 속도는 거의 그대로입니다.

**설치**
1. 게임을 끄고, 이 페이지의 **Code > Download ZIP** 으로 받아 압축을 풉니다.
2. `install.bat` 을 실행합니다. 스팀에서 게임 폴더를 찾아 파일을 넣고 시작 설정을 바꿉니다. 원래 설정은 옆에 복사해 둡니다.
3. 게임이 업데이트되거나 파일 무결성 검사를 하면 다시 실행합니다.

**지우기:** `uninstall.bat` 을 실행하거나 스팀에서 파일 무결성 검사를 합니다.

**처음 버전(2026-12-27)을 설치하셨다면:** 게임이 켜지자마자 꺼지는 문제가 있었습니다. 새 `install.bat` 을 다시 실행하거나 `uninstall.bat` 으로 지우면 됩니다.

**알아두기:** PC 한 대에서만 시험한 베타입니다. 세이브를 먼저 백업해 주세요. 소스는 `src` 에 모두 있습니다.
