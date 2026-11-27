SEDO & MNO - extracted assets
Each *_sheet is a horizontal strip: frame i is at x = i*frameWidth (see sprites.json).
Sedo (player): s_idle, s_run, s_jump, s_crouch, s_fall, s_crawl  (587x392 per frame, scale 1.5 -> draw width ~ 587/2/1.5)
Others: sedo_big / mno_big (menu heroes), mno_seq (ending, 6 frames 380x500), m0/m1/m2 (520x800 frames), coin, heart, ui_* buttons, bg / bgfull backgrounds, icon.

Draw frame (canvas):
  const s=(scale||1)/2/1.5, w=587, h=392;
  ctx.save(); ctx.translate(x,y); if(flip) ctx.scale(-1,1);
  ctx.drawImage(img, f*w,0,w,h, -w*s/2, -h*s, w*s, h*s); ctx.restore();
  // x,y = feet position (bottom center)
Frame choice: idle 5fps, run fps=max(8,|vx|/19), jump by vertical velocity, fall 8fps, crouch 10fps.
