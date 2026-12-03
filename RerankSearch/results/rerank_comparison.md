# M3: Query Expansion & Re-Ranking

Queries: 38. A query counts as a hit when the retrieved chunk contains the expected source sentence. Rank `-` = not in the top 20.

## Summary (all queries)

| Pipeline | Top-1 | Top-3 | Found in top 20 | MRR |
|---|---|---|---|---|
| hybrid | 11/38 | 17/38 | 27/38 | 0.396 |
| hybrid+rerank | 19/38 | 22/38 | 27/38 | 0.549 |

## Showcase: first 5 queries where `hybrid` had the answer outside the top 3

| Query | hybrid | hybrid+rerank | In top 3 now? |
|---|---|---|---|
| What actually provides the electrons that replace those lost by chl... | #4 | #1 | yes |
| Why does photosynthesis produce oxygen? | #7 | #2 | yes |
| What happens to the electron during the light-dependent reactions b... | #10 | #9 | no |
| How much carbon is recovered during the salvage pathway of photores... | #11 | #6 | no |
| Who independently developed packet switching for computer networks ... | #14 | #19 | no |

## Top-3 movement, `hybrid` -> `hybrid+rerank` (post-hoc)

Entered the top 3:

- What actually provides the electrons that replace those lost by chl...: #4 -> #1
- Why does photosynthesis produce oxygen?: #7 -> #2
- What technologies marked the beginnings of the Internet beyond ARPA...: #5 -> #2
- What was the World Wide Web's original conceptual purpose?: #4 -> #3
- What is the fundamental goal of an AI system according to the moder...: #5 -> #1

Left the top 3:

None.

Net change in top-3 hits: +5

## Regressions (`hybrid+rerank` worse than `hybrid`)

- Who independently developed packet switching for computer networks ...: #14 -> #19
- Has AI always been dominated by machine learning and neural networks?: #5 -> #10

## All queries

| Id | Query | hybrid | hybrid+rerank |
|---|---|---|---|
| photo-01 | What actually provides the electrons that replace those lost by chl... | #4 | #1 |
| photo-02 | Why does photosynthesis produce oxygen? | #7 | #2 |
| photo-03 | Is green light the most effective wavelength for photosynthesis in ... | #2 | #1 |
| photo-04 | What happens to the electron during the light-dependent reactions b... | #10 | #9 |
| photo-05 | How does photosynthesis generate ATP without directly using light t... | - | - |
| photo-06 | What is the key difference between cyclic and non-cyclic light reac... | #1 | #1 |
| photo-07 | How efficient is photosynthesis in typical plants at converting lig... | #3 | #1 |
| photo-08 | What limits photosynthetic efficiency in real plants? | #1 | #1 |
| photo-09 | Why can RuBisCO reduce photosynthetic productivity instead of alway... | - | - |
| photo-10 | What is the consequence when RuBisCO binds oxygen instead of carbon... | #1 | #1 |
| photo-11 | How much carbon is recovered during the salvage pathway of photores... | #11 | #6 |
| photo-12 | How much energy does global photosynthesis capture compared with hu... | #1 | #1 |
| photo-13 | What pigment absorbs light in the first stage of photosynthesis? | - | - |
| internet-01 | What problem did packet switching solve compared with traditional t... | - | - |
| internet-02 | Why was a distributed network considered important for military com... | #1 | #1 |
| internet-03 | Who independently developed packet switching for computer networks ... | #14 | #19 |
| internet-04 | What important networking principle emerged from Donald Davies' work? | #18 | #9 |
| internet-05 | When and where was the first ARPANET link established? | - | - |
| internet-06 | What happened when the first ARPANET message was transmitted? | - | - |
| internet-07 | Was the Internet created by a single country or through internation... | #1 | #1 |
| internet-08 | What technologies marked the beginnings of the Internet beyond ARPA... | #5 | #2 |
| internet-09 | When did commercial Internet service providers first emerge accordi... | #2 | #1 |
| internet-10 | What was the World Wide Web's original conceptual purpose? | #4 | #3 |
| internet-11 | How rapidly did the Internet take over global telecommunications? | - | - |
| internet-12 | Why did researchers in the 2000s believe the existing Internet arch... | #3 | #1 |
| internet-13 | When was the first ARPANET message sent? | - | - |
| ai-01 | What is the fundamental goal of an AI system according to the moder... | #5 | #1 |
| ai-02 | Has AI always been dominated by machine learning and neural networks? | #5 | #10 |
| ai-03 | What caused the major acceleration of AI after 2012? | - | - |
| ai-04 | What caused deep learning's breakthrough besides new algorithms? | - | - |
| ai-05 | Is it fully understood why deep learning performs so well across ma... | #1 | #1 |
| ai-06 | Why did symbolic AI struggle with commonsense reasoning? | - | - |
| ai-07 | What does Moravec's paradox reveal about AI difficulty? | #1 | #1 |
| ai-08 | Why can modern statistical AI systems be difficult to explain? | #1 | #1 |
| ai-09 | Can machine learning systems become biased even when developers do ... | #2 | #1 |
| ai-10 | Where can algorithmic bias cause serious real-world harm? | #1 | #1 |
| ai-11 | What does generative AI actually learn from its training data? | #1 | #1 |
| ai-12 | Has AI historically experienced periods where funding and enthusias... | #3 | #1 |
