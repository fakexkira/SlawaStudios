# TikTok Shop starter kit (Germany)

- `posts/<name>/`: five finished German carousels. Upload `1.jpg`, `2.jpg`, ... in order and paste `caption.txt`.
- `index.html`: the page with steps, dates, prompts and the product slide maker. To run it from this folder, serve it (`python3 -m http.server`) and open it in a browser.
- `build/posts.js`: all slide texts and captions. Change them, then run `node build/render.js` (needs Playwright) to make the pictures again.

The two product posts for NONSTOP CARDS need photos of the real box and cards, so they are not exported here.

Background photos: [Poly Haven](https://polyhaven.com), CC0. Font: TikTok Sans, licence in `build/tiktok-sans-LICENSE.txt`.
