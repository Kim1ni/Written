# Loudly Written: The Story Behind the App

Hi, I'm Gabriel, a fourth-year Software Engineering student at the Co-operative University of Kenya. I love books, and movie adaptations are what got me reading in the first place.

One evening, fresh from an exam that had kicked me in the butt, I wandered into a dark second-hand shop and found Percy Jackson (The first one). At home there was a blackout, my phone and laptop were dead. It was getting late, so I read it by candlelight. I finished it in three days, then spent three hours hunting shop to shop for the sequel. Books were getting expensive, so I turned to the internet - free public-domain ones of course - but PDF readers made me lose my place, made me sensitive to light, and their robotic text-to-speech tired my ears and my eyes. Then TikTok showed me what worked: highlighted captions and natural voices. Yes, the irony.

So I built Loudly Written: doomscrolling, but for reading. Import any EPUB or PDF, and a Koog AI agent works out the title, tags and real chapter boundaries, turning the book into podcast-style chapters. Voices run offline, on the device. The text view recreates my blackout: a dark page, a warm torch that follows the sentence being spoken, and autoscroll, so you never lose your line and your eyes get a rest, all with a similar format.

It's a Kotlin Multiplatform app for Android and desktop, with about 95% of the code shared: Compose Multiplatform, Koog, Room, Sherpa-ONNX and Piper for speech. Without an API key it falls back to a simpler metadata reader. I prototyped in Google AI Studio, used Claude to refine the prompts, and drew the architecture in draw.io. The comments in implementation plan in Android Studio do not get enough love either, just amazing.

It began as a way to read for free. It became a way to read the way I did that first night.
