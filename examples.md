Example 1:
"ABC" -> morse

```bash
curl -s -X POST -H "Content-Type: application/json" -d '{"text":"ABC"}' http://localhost:8080/api/encode
{"morse":".- -... -.-."}
```

Example 2:
".- .----" -> "A1"

```bash
curl -s -X POST -H "Content-Type: application/json" -d '{"morse":".- .----"}' http://localhost:8080/api/decode
{"text":"A1",skippedTokens":[]}
```

Example 3:
"HI THERE !" -> morse

```bash
curl -s -X POST -H "Content-Type: application/json" -d '{"text":"HI THERE !"}' http://localhost:8080/api/encode
{"morse":".... ..    - .... . .-. .    -.-.--"}
```

Example 4:
morse -> "HI THERE !"

```bash
curl -s -X POST -H "Content-Type: application/json" -d '{"morse":".... ..    - .... . .-. .    -.-.--"}' http://localhost:8080/api/decode
{"text":"HI THERE !","skippedTokens":[]
```

Example 5:
"ABC" -> morse sound

```bash
curl -s -X POST -H "Content-Type: application/json" -d '{"text":"MORSE CODE"}' http://localhost:8080/api/encode-sound -o "test.mp3"
file test.mp3
test.mp3: Audio file with ID3 version 2.4.0, contains: MPEG ADTS, layer III, v1, 192 kbps, 44.1 kHz, Monaural
```