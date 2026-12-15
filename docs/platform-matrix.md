# Platform compatibility matrix

Compatibility is model-, OS-, browser-, DRM- and region-dependent. A platform family is not automatically supported because it is a Smart TV.

| Platform | Priority | Client approach | Status |
|---|---:|---|---|
| Android TV | 1 | Flutter Android TV UI + approved launch handoff | Feasibility not tested |
| Google TV | 1 | Android TV-compatible build + approved launch handoff | Feasibility not tested |
| Android phone/tablet | 2 | Flutter mobile UI + approved app/browser handoff | Not tested |
| Samsung Tizen | 3 | Separate native/web client if feasible | Research required |
| LG webOS | 3 | Separate native/web client if feasible | Research required |
| Other Smart TV OS | Later | Evaluate individually | Not committed |

## Device test record template
- Manufacturer/model:
- OS/version/build:
- Region:
- Browser/app version:
- Controller model/connection:
- Install result:
- Remote/focus navigation:
- Microsoft sign-in result:
- Official cloud launch result:
- Audio/video result:
- Resume/network recovery:
- Defects and evidence:

## Support policy
Do not publish 'works on all Smart TVs'. Publish a tested device/OS list and clearly label untested devices. If a TV cannot install the app, consider a supported external Android TV/Google TV device as a separate fallback, without promising it fixes every streaming limitation.