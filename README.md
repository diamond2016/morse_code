## Text to Morse Code Converter

# Use
* /api/encode {"text": test) encodes test in morse code
* /api/decode ("morse": ".- -..."): decodes morse into text

# Design
The morse code is contained in a dictionary of JSON data, { code, value }. 
All text is converted to upper case, multiple spaces are reduced to one. 
The "brief pause" in morse is one char, the long pause between words is four chars (tab in spaces)
