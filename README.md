# XIX messenger for VK

XIX is a community-maintained, open-source VK messenger focused on conversations. It is a fork of [XVIII](https://github.com/RedFox3/XVII) by RedFox3, which in turn is based on [XVII](https://github.com/TwoEightNine/XVII) by TwoEightNine. XIX is maintained by [dm1sh](https://github.com/dm1sh); see [CONTRIBUTORS.md](CONTRIBUTORS.md) for attribution.

Features inherited from the upstream projects include:

- Secret chats and custom appearance
- Stealth settings and multiple accounts
- Self-destructing and scheduled messages
- An event journal

## Downloads

Get published builds from [XIX GitHub releases](https://github.com/dm1sh/XIX/releases). Branch builds are available from [GitHub Actions](https://github.com/dm1sh/XIX/actions). The upstream project's Play Store and F-Droid listings are not XIX releases.

## Links

- [Privacy policy](privacy.md) · [Политика конфиденциальности](privacy_ru.md)
- [Child safety policy](csae.md)
- [Issue tracker](https://github.com/dm1sh/XIX/issues)
- [Upstream XVIII VK community](https://vk.com/xviii_app) (not an official XIX support channel)

## Compatibility and identity

XIX retains the inherited legacy VK authorization and messaging integration. Availability depends on VK and the account/application's permissions. The existing Android application ID and internal identifiers are retained to avoid disrupting installed data; changing the display name does not change the signing certificate. Builds signed with a different key cannot update an existing installation.

## License

XIX is distributed under the GNU General Public License, version 3 or later. See [LICENSE](LICENSE). Existing copyright notices and contributor attribution are retained.
