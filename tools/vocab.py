"""Vosk model ki shabd list nikaalta hai (OpenFst symbol table), taaki app jaane ki naam model mein hai ya nahi."""
import os
import struct
import sys

model, out = sys.argv[1], sys.argv[2]
graph = os.path.join(model, "graph")
words = []
fst = os.path.join(graph, "Gr.fst")
# Grammar sirf "dynamic graph" wale model (Gr.fst + HCLr.fst) mein chalti hai
if os.path.exists(fst) and os.path.exists(os.path.join(graph, "HCLr.fst")):
    data = open(fst, "rb").read()
    pos = data.find(struct.pack("<i", 2125658996))  # symbol table magic
    if pos >= 0:
        pos += 4

        def string():
            global pos
            (n,) = struct.unpack_from("<i", data, pos)
            value = data[pos + 4:pos + 4 + n]
            pos += 4 + n
            return value.decode("utf-8", "replace")

        string()
        pos += 8
        (size,) = struct.unpack_from("<q", data, pos)
        pos += 8
        for _ in range(size):
            words.append(string())
            pos += 8

with open(out, "w", encoding="utf-8") as f:
    f.write("\n".join(words) + "\n")
print("::notice title=Wake vocab::words=%d jarvis=%s priya=%s hey=%s graph=%s" % (
    len(words), "jarvis" in words, "priya" in words, "hey" in words, ",".join(sorted(os.listdir(graph)))))
names = ["maya", "tara", "nova", "zara", "siri", "alexa", "friday", "riya", "priya", "anu", "neha", "meera",
         "sara", "angel", "pooja", "sonia", "anjali", "jenny", "lucy", "rani", "aurix"]
print("::notice title=Names in vocab::" + " ".join(n for n in names if n in words))
