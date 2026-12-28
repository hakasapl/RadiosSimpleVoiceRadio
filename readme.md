# Radio's Simple Voice Radio

This fabric mod implements a simple radio system, designed to be used on vanilla servers (no added blocks/items), and users can still play on the server without this mod installed, they just won't get the radio features.

## Design Specification

The initial spec was designed by [Radio_Iron](https://namemc.com/profile/Radio_Iron.1). The final product is *mostly* the same as this spec.

![Initial design spec drawing by Radio_Iron](https://github.com/hakasapl/RadiosSimpleVoiceRadio/blob/master/design.jpg?raw=true)

## AI Usage

This project uses a locally hosted AI server that runs the `QWEN3.8-27B` model. It was used primarily for research and discovery. Cloud-based generative AI such as Claude, ChatGPT, etc. were not used at all.

## Credits

* [Radio_Iron](https://namemc.com/profile/Radio_Iron.1) - The initial design spec of this mod was made by Radio_Iron
* [AudioPlayer](https://github.com/henkelmax/audio-player) by HenkelMax - This mod was used as a reference for several features of RSVR
* [Simple Voice Chat](https://github.com/henkelmax/simple-voice-chat) by HenkelMax - Of course none of this is possible without SVC
* [Fabric Project](https://github.com/FabricMC) - The modloader and API I use that facilitates everything
