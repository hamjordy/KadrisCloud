# Microsoft Xbox Cloud Gaming — device support research

Research date: 2026-12-15

## Official public information reviewed

Microsoft's Xbox on TVs page currently lists selected Amazon Fire TV devices, selected LG TVs on webOS 24 or newer (including selected older models after qualifying updates), selected Samsung Smart TVs, and selected VIDAA OS devices. It does not list generic Android TV / Google TV as a supported TV-app platform on that page.

Microsoft's cloud gaming page also describes supported Android phones/tablets and selected TV platforms. Game availability varies by region, subscription plan and platform.

Sources:
- https://www.xbox.com/nl-NL/xbox-on-tvs/
- https://www.xbox.com/en-US/cloud-gaming
- https://news.xbox.com/en-us/2025/12/19/getting-started-with-xbox-cloud-gaming/

## Product impact

- Android TV / Google TV remains our first target for the Kadris Cloud companion interface, but the official Xbox streaming handoff on generic Android TV is a feasibility risk and must be tested before promising playback.
- Samsung, LG and VIDAA have selected officially supported TV models; this is not universal support across every model or year.
- Fire TV is another selected supported device family worth including in the later platform matrix.
- The Kadris Cloud app may be installable on a TV while the official cloud streaming experience itself remains unsupported on that device. Treat app compatibility and stream compatibility as separate test results.
- Do not claim universal Smart TV support. Publish a tested model/OS list and offer clear fallback behavior where official launch is unavailable.

## Phase 1 action items

- [ ] Verify Microsoft support and launch path for the exact TCL Android/Google TV model.
- [ ] Test official Xbox Cloud Gaming website/browser behavior on the target Android TV version.
- [ ] Verify supported TV model lists for Samsung, LG, VIDAA and Fire TV in the intended region.
- [ ] Keep streaming launch disabled or clearly marked unsupported when the official experience cannot be launched reliably.
