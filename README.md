# ♟️ Chess

A chess game built in Java, with a graphical board, sound effects, and a chess engine
written from scratch — no external libraries, no chess dependencies.

<img width="1000" height="785" alt="image" src="https://github.com/user-attachments/assets/a4671b82-7a54-4a4f-8d1d-59eeb175d876" />

## Features

**Play**
- Play against the built-in bot, against another person at the same board, or watch the
  bot play itself
- Choose your colour — the bot moves first if you take Black
- Five difficulty levels, from one that hangs pieces to one that is hard to beat

**Rules**
- Full rule enforcement, including castling, en passant, and underpromotion
- Castling is refused out of check, through an attacked square, and into check
- Checkmate and stalemate are both detected by generating moves, so pins, double check,
  blocking, and capturing the checking piece all work without being special cases
- Move generation is verified against published perft counts to depth 4

**Board**
- Legal moves are marked when you pick a piece up — a dot on an empty square, a ring
  round a piece you can take
- The two squares of the last move stay tinted, so a move the bot made is easy to spot
- The king's square flashes red when it is in check, and stays red on checkmate
- An illegal drop flashes the square you tried to move to
- Resize the window freely; the board scales and stays centred
- Sound effects for moves, captures, castling, check, promotion, and the end of the game

## Running it

**Prerequisites:** Java 17 or newer.

From VS Code, open the repo and run `Chess.java`.

From a terminal:

```bash
javac *.java
java Chess
```

A dialog asks how you want to play before the board appears.

### Tests

```bash
./tests/run.sh
```

61 scenarios covering the rules, move generation, the engine, mouse input, and the
board's visual feedback. Each one runs in its own JVM, because the board is held in
static fields and cannot be reset part way through.

## How to Play

- **Drag** a piece to move it — press on it, drag to the square, and release. The
  squares you can legally reach are marked while you hold it.
- A move that is not legal snaps back and flashes the square red.
- When a pawn reaches the far side, pick what it becomes from the column beside the
  board.
- White moves first.

## Project Structure

```
chess/
├── images/              # Piece sprites
├── sfx/                 # Sound effects
├── tests/               # Test suites, run with tests/run.sh
│
├── Chess.java           # Entry point
├── StartupDialog.java   # Asks how to play, once, before the game starts
├── GameConfig.java      # Who plays which colour, and how hard the bot tries
│
├── GamePanel.java       # Game loop, drawing, mouse handling
├── Board.java           # Draws the squares
├── Flash.java           # A square that lights up and fades back
│
├── Position.java        # A board the rules can be asked about, and copied
├── Move.java            # One move, written and read in UCI notation
├── Piece.java           # Base class for all pieces
├── King.java            # Each piece knows how it is allowed to move
├── Queen.java
├── Rook.java
├── Bishop.java
├── Knight.java
├── Pawn.java
│
├── ChessEngine.java     # The bot: picks a move, thinks on its own thread
├── Search.java          # Alpha-beta search with iterative deepening
├── Evaluator.java       # Scores a position
├── Difficulty.java      # The five levels
│
├── MouseListener.java   # Mouse input, converted back to board coordinates
└── SoundEffect.java     # Sound playback
```

## How the bot works

The engine is an alpha-beta negamax search with iterative deepening. It scores positions
on material plus piece-square tables, orders captures first so that more of the tree gets
cut away, and gives up cleanly when its time runs out — so there is always a finished
answer in hand.

It thinks on a background thread, on its own private copy of the board, and hands back
only the move it chose. The board being drawn is never touched by anything but the event
thread.

Difficulty is not just search depth. A shallow search still never misses a piece it can
take for free, which feels less like a beginner and more like a strange machine. So each
level also has a chance of throwing a move away on purpose, and a window within which it
will happily pick a slightly worse move — which keeps it from playing the same game every
time.

| Level | Looks ahead | Blunders | Thinks for |
|---|---|---|---|
| Beginner | 1 move | 35% | 0.5–1.5s |
| Casual | 2 moves | 20% | 0.8–2.5s |
| Club | 3 moves | 8% | 1.0–3.0s |
| Strong | 4 moves | 2% | 1.5–4.0s |
| Maximum | as deep as it can | never | 2.0–5.0s |

The bot also waits before playing, even when it decided quickly, because a move that
appears the instant you release your own piece does not feel like a game against
somebody.

## Tech Stack

- **Language:** Java
- **UI:** Java Swing
- **Audio:** Java Sound API
- **Engine:** written from scratch — no chess libraries

## Future Improvements

- Draws by the fifty-move rule, threefold repetition, and insufficient material
- A new game without restarting, and a result dialog at the end
- Move history panel (moves are already recorded, just not shown)
- Online play against another person

## Author

Dayanandh Saravanan — [GitHub](https://github.com/dayanandh-saravanan)
