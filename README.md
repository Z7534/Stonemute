# 🔇 Stonemute – LiteBans <-> SimpleVoiceChat Mute-Sync

Willkommen in der offiziellen Dokumentation für **Stonemute** (Version 1.3.0).  
Stonemute ist ein schlankes, hochperformantes Paper-26.2-Plugin (Java 25), das aktive **LiteBans**-Mutes automatisch auf **SimpleVoiceChat** überträgt.

---

## 📑 Inhaltsverzeichnis
1. [Übersicht & Features](#-übersicht--features)
2. [Befehle & Berechtigungen](#1-befehle--berechtigungen)
3. [Abhängigkeiten & Konfiguration](#2-abhängigkeiten--konfiguration)
4. [Kompilierung & Entwicklung](#3-kompilierung--entwicklung)
5. [Changelog v1.0.1](#4-changelog-v101)
6. [Changelog v1.1.0](#changelog-v110)
7. [Changelog v1.1.1](#changelog-v111)
8. [Changelog v1.1.2](#changelog-v112)
9. [Changelog v1.2.0](#changelog-v120)
10. [Changelog v1.3.0](#changelog-v130)

---

## 🧩 Übersicht & Features

* **Automatischer Mute-Sync:** Gemutete Spieler in LiteBans (inkl. netzwerkweiter Mutes) werden im SimpleVoiceChat sofort stummgeschaltet.
* **Echtzeit-Events:** Reagiert direkt auf LiteBans-Mute/Unmute-Events sowie Spieler-Joins (`LiteBansHook`, `PlayerConnectionListener`, `MuteService`).
* **LuckPerms-Bypass:** Optionaler Bypass über `stonemute.bypass` (auch über LuckPerms-API geprüft).
* **SmallCaps-Actionbar:** Informiert gemutete Spieler im Voicechat über eine sauber in SmallCaps formatierte MiniMessage-Actionbar (`VoiceChatHook`).

---

## 1. Befehle & Berechtigungen

### 🔹 Befehle
| Befehl | Beschreibung | Berechtigung |
| :--- | :--- | :--- |
| `/stonemute` | Zeigt Plugin-Version und Hilfehinweis | - |
| `/stonemute reload` | Lädt `config.yml` neu und aktualisiert alle aktiven Mute-Status | `stonemute.admin` |

### 🔹 Berechtigungen
| Permission | Standard | Beschreibung |
| :--- | :---: | :--- |
| `stonemute.admin` | `op` | Erlaubt das Neuladen von Stonemute (`/stonemute reload`) |
| `stonemute.bypass` | `false` | Spieler kann trotz aktivem LiteBans-Mute im Voicechat sprechen |

---

## 2. Abhängigkeiten & Konfiguration

* **Benötigt (`depend`):** `voicechat` (SimpleVoiceChat), `LiteBans`
* **Optional (`softdepend`):** `LuckPerms`
* **Konfiguration:** `plugins/Stonemute/config.yml`

---

## 3. Kompilierung & Entwicklung

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.3"
.\gradlew.bat build --no-daemon
```
Die fertige JAR liegt unter `build/libs/Stonemute-1.0.1.jar`.

---

## 4. Changelog v1.0.1

### 🧹 Code-Cleanup
* **Versionierung:** Plugin auf Version `1.0.1` angehoben.
* **Dead-Code entfernt:** Ungenutzte statische Instanz und ungenutzte Getter (`getInstance`, `getSettings`, `getMuteService`) aus `Stonemute.java` entfernt.

---

## Changelog v1.1.0

### 🔄 Automatisches Config-Update & GitHub-Update-Checker
* **Versionierung:** Plugin auf Version `1.1.0` (`+0.1.0` Minor) angehoben.
* **Automatisches Config-Update (`ConfigUtil.loadAndSync`):** Fehlende Optionen in `config.yml` werden bei Start & `/stonemute reload` automatisch aus dem JAR ergänzt.
* **GitHub-Update-Checker:** Prüft beim Start asynchron auf neue Releases (`Z7534/Stonemute`) und informiert Admins (`stonemute.admin`) beim Join.

---

## Changelog v1.1.1

### 🧹 Memory-Leak- & Thread-Safety-Fixes
* **Versionierung:** Plugin auf Version `1.1.1` (`+0.0.1` Patch) angehoben.
* **Offline-Guard & Thread-Safety (`MuteService`):** Verhindert das Wiedereinfügen bereits ausgeloggter Spieler in den `muted`-Cache bei laufenden Async-Queries; `settings` ist nun `volatile`.
* **`HttpClient`-Cleanup:** `GitHubUpdateChecker` schließt `HttpClient` per `try-with-resources`.

---

## Changelog v1.1.2

* **Versionierung:** Patch-Update auf `1.1.2`.
* **Build-Fix:** Die Version in der `plugin.yml` wurde nicht neu erzeugt, daher zeigte `/pl` eine alte Version. `processResources` registriert Version und Beschreibung nun als Task-Inputs.

---

## Changelog v1.2.0

### 🔔 Live GitHub-Release-Update-Benachrichtigung im Chat
* **Versionierung:** Plugin auf Version `1.2.0` (`+0.1.0` Minor) angehoben.
* **Live-Update-Checker (`GitHubUpdateChecker`):**
  * Prüft im laufenden Betrieb alle 5 Minuten asynchron mit HTTP-`ETag`/`If-None-Match` (`304 Not Modified`) auf neue GitHub Releases.
  * Informiert alle aktuell online befindlichen Admins (OP oder `stonemute.admin`) sofort im Chat per klickbarer SmallCaps-Nachricht mit einheitlichem `»`-Prefix & Hover-URL (1× pro neuer Version, Join-Hinweis bleibt zusätzlich aktiv).

---

## Changelog v1.3.0

### ⏱️ Restdauer & Grund im Voice-Mute + Reload- & Performance-Fixes
* **Versionierung:** Plugin auf Version `1.3.0` (`+0.1.0` Minor) angehoben.
* **Restdauer & Grund in Voice-Mute-Nachricht (`MuteService`, `StonemuteConfig`, `VoiceChatHook`):**
  * LiteBans-Abfragen cachen nun einen `MuteInfo`-Record (`reason`, `untilMillis`) statt nur eines `boolean` (inkl. sofortiger Ablaufprüfung im Cache).
  * Neue MiniMessage-Platzhalter `<reason>` und `<duration>` (schön formatiert auf Deutsch in SmallCaps, z. B. `2ᴛ 4ꜱᴛᴅ 15ᴍɪɴ`, `35ꜱᴇᴋ` oder `ᴘᴇʀᴍᴀɴᴇɴᴛ`) in `messages.muted-actionbar` (sicher via `Placeholder.unparsed`).
* **Reload-Bug behoben (`VoiceChatHook`, `LuckPermsHook`):** Greifen nun live auf die aktuelle `StonemuteConfig` (`plugin.getSettings()`) zu und nutzen vor-gecachte MiniMessage-`Component`s.
* **LiteBans N-Query-Storm behoben (`LiteBansHook`):** `entryAdded`/`entryRemoved` aktualisiert gezielt nur den betroffenen Spieler (`entry.getUuid()`) bzw. bei IP-Mutes nur Online-Spieler mit derselben IP statt `refreshAll()`.
