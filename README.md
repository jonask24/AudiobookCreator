# Audiobook Creator
A desktop application that turns a folder of audio files into one neat M4B audiobook, with title, author, series and cover art.

<img src="./screenshots/dark-mode.png" alt="Audiobook Creator in dark mode" width="800" />

## Features
- **One File per Book**: Turn any number of audio files into a single M4B audiobook
- **Drag & Drop**: Drop files or whole folders and they line up in the right order, ready to rearrange if you want
- **Smart Metadata**: Title, author, series and book number, with suggestions that save typing when you work through a series
- **Cover Art**: Give your book a cover. Images found with your files are suggested automatically
- **Audio Quality**: Keep the full quality of your files or make smaller ones that still sound good, and see the size before you start
- **Parallel Processing**: Process several audiobooks at once, using as many CPU threads as you choose
- **Safe by Design**: Cancelled or failed runs leave nothing behind, and nothing is overwritten unless you say so
- **Dark and Light Theme**: Choose your preferred visual style
- **Privacy Friendly**: Works completely offline with no data collection

## Supported Audio Formats
- MP3 (.mp3)
- WAV (.wav)
- AAC (.aac, .m4a)
- FLAC (.flac)
- OGG (.ogg)
- M4B (.m4b)

## Installation

### Windows
1. Download the latest `.exe` file from the [Releases](https://github.com/jonask24/AudiobookCreator/releases) page
2. Run the installer and follow its instructions

### Linux (Debian based)
1. Download the latest `.deb` file from the [Releases](https://github.com/jonask24/AudiobookCreator/releases) page
2. Install it with the package manager, with the name of the downloaded file:  
   `sudo apt install ./audiobook-creator_x.x_amd64.deb`
3. If you want to remove the application:  
   `sudo apt remove audiobook-creator`

### Without installing (Linux and Windows)
1. Make sure that Java 25 or newer is installed
2. Download the latest `.jar` file from the [Releases](https://github.com/jonask24/AudiobookCreator/releases) page
3. Start it, with the name of the downloaded file:  
   `java -jar audiobook-creator-x.x.jar`
