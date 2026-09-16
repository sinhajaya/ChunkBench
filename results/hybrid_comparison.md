# Hybrid Search vs. Vector-Only — Side-by-Side Comparison

| Query | vector-only rank | keyword-bm25 rank | hybrid-rrf rank | Hybrid wins? |
|---|---|---|---|---|
| What pigment absorbs light in photosynthesis? | #1 | #1 | #1 | — |
| What process splits water during oxygenic photo... | #1 | #12 | #5 | — |
| Why is oxygen released during photosynthesis? | #2 | not found | #5 | — |
| What molecule is reduced to produce NADPH? | #1 | #2 | #1 | — |
| What is the role of ATP synthase in photosynthe... | #3 | #1 | #1 | ✅ YES |
| What does cyclic photophosphorylation produce? | #1 | #3 | #1 | — |
| How efficient are plants at converting light in... | #2 | #1 | #1 | ✅ YES |
| What factors affect photosynthetic efficiency? | #1 | not found | #4 | — |
| Why can RuBisCO bind oxygen instead of carbon d... | #15 | #14 | #10 | ✅ YES |
| What is photorespiration and does it produce su... | #9 | #1 | #1 | ✅ YES |
| How much carbon is returned to the Calvin-Benso... | not found | #3 | #13 | ✅ YES |
| How much energy does global photosynthesis capt... | #1 | #2 | #1 | — |
| What does ARPANET stand for? | not found | not found | not found | — |
| What is packet switching? | #1 | #6 | #1 | — |
| Who independently developed packet switching in... | #8 | #2 | #5 | ✅ YES |
| What networking principle emerged from Donald D... | #5 | #1 | #1 | ✅ YES |
| Where was the first ARPANET link established? | #2 | #1 | #1 | ✅ YES |
| What happened during the first attempt to send ... | not found | not found | not found | — |
| Was the Internet created entirely in the United... | #1 | #13 | #1 | — |
| What technologies helped establish the global I... | #28 | not found | not found | — |
| When did commercial Internet service providers ... | #8 | #2 | #1 | ✅ YES |
| What was the original purpose of the World Wide... | #4 | #9 | #4 | — |
| What percentage of telecommunications informati... | #1 | #1 | #1 | — |
| Why did researchers believe the existing Intern... | #17 | #15 | #30 | — |
| What is the goal of an AI agent? | #3 | not found | #6 | — |
| Has AI research always followed one unified the... | #6 | #1 | #1 | ✅ YES |
| What hardware helped accelerate neural networks... | not found | not found | not found | — |
| What enabled the breakthrough of deep learning ... | not found | #28 | not found | — |
| Why does deep learning work so well? | #2 | #1 | #1 | ✅ YES |
| What kinds of tasks were difficult for symbolic... | #4 | #4 | #3 | ✅ YES |
| What is Moravec's paradox? | #2 | #1 | #2 | — |
| Why are modern statistical AI systems difficult... | #4 | #1 | #2 | ✅ YES |
| Can machine learning become biased because of t... | #5 | #2 | #3 | ✅ YES |
| Which real-world areas can be affected by algor... | #1 | #8 | #1 | — |
| What do generative AI models learn from their t... | #1 | #1 | #1 | — |
| What are AI winters? | #4 | not found | #7 | — |

**Hybrid outperformed vector-only on 14 / 36 queries.**
