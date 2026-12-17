# German-owned hosting for Poligent

Checked on 2026-12-17. The question: which German-owned cloud can run the whole Compose stack, plus an open chat model, in data centers in Germany? It is the German counterpart to [swiss-hosting.md](swiss-hosting.md). Prices are list prices without VAT unless stated. German VAT is 19 % ([§ 12 UStG](https://www.gesetze-im-internet.de/ustg_1980/__12.html)). A month is 730 hours unless the provider says otherwise. Model prices already in [llm-providers.md](llm-providers.md#6-german-hosters-of-open-models) are linked, not repeated.

## Summary

- **Hetzner** fits best for an individual. It is German, self-serve for consumers, and the cheapest by far: a 4 vCPU / 8 GB / 80 GB VM (CX33) costs €8.99 a month in Nuremberg. Since 1 December 2026 it also hosts open chat models and BGE-M3 through an OpenAI-style API. But inference runs in Germany or Finland, without a way to pin it, and Hetzner has a US subsidiary for its US sites. On the check date every cloud plan showed "currently unavailable".
- **STACKIT** (Schwarz Group) is the most "sovereign" offer: only German and Austrian regions, managed Postgres with pgvector, managed Kubernetes and hosted models. It sells only to businesses (§ 14 BGB) and costs about €103 a month for the same VM.
- **IONOS** (63.8 % United Internet) sells a 4 vCore / 8 GB VPS to consumers for €22 a month incl. VAT. Its cloud platform, with managed Postgres (pgvector), Kubernetes and the AI Model Hub, is for businesses only. IONOS has US data centers and US subsidiaries.
- **T Cloud Public** (Deutsche Telekom, formerly Open Telekom Cloud) is enterprise-grade and business-only: about €169 a month for the VM on demand. Its model API needs at least €1,000 a month. Telekom controls T-Mobile US.
- **noris network** is founder-owned with no US ties found, but sells custom enterprise cloud with no public prices.
- **No German candidate is free of US ties.** Hetzner and IONOS have US subsidiaries, Telekom controls T-Mobile US, and STACKIT's group owns Lidl US. Only noris has none found. The Swiss pick, Infomaniak, has no US parent or subsidiary found.
- **Excluded:** netcup (Austrian Anexia), gridscale (French OVHcloud), plusserver (British BC Partners), Contabo (US KKR).

## Comparison

| Provider      | Owner                                           | Foreign-owned | Data centers                                      | CLOUD Act exposure               | VM / Kubernetes                  | Managed Postgres, pgvector | GPU                             | Hosted open models, OpenAI API                                                      | VM 4 vCPU / 8 GB / ~50 GB, per month | Individual sign-up  |
| ------------- | ----------------------------------------------- | ------------- | ------------------------------------------------- | -------------------------------- | -------------------------------- | -------------------------- | ------------------------------- | ----------------------------------------------------------------------------------- | ------------------------------------ | ------------------- |
| Hetzner       | Hetzner Online GmbH; shareholders not confirmed | No            | Own: Nuremberg, Falkenstein, Helsinki; colo US/SG | US subsidiary Hetzner US LLC     | Yes / no managed K8s             | No                         | Dedicated, from €214 (Helsinki) | Yes: GLM 5.3, Qwen4 35B, Bienenelfe 1, BGE-M3; DE or FI                             | €8.99 (CX33, 80 GB)                  | Yes                 |
| STACKIT       | Schwarz Group (privately held)                  | No            | eu01 Germany, eu02 Austria                        | Group owns Lidl US, LLC          | Yes / managed K8s (€71.71)       | Yes, pgvector listed       | From €1,254.89                  | Yes, see [llm-providers.md](llm-providers.md#6-german-hosters-of-open-models)       | about €103 (c1.3 + 50 GB)            | No, businesses only |
| IONOS         | United Internet AG, 63.8 %                      | No            | Berlin, Frankfurt; also US, UK, ES, FR            | US subsidiaries, US data centers | VPS; cloud VMs / managed K8s B2B | Yes (B2B), pgvector 0.8    | Yes (B2B), no public price      | Yes (B2B), see [llm-providers.md](llm-providers.md#6-german-hosters-of-open-models) | €18.49 (VPS L+, 240 GB; €22 gross)   | VPS yes, cloud no   |
| T Cloud       | Deutsche Telekom (German state and KfW 28.6 %)  | No            | Magdeburg / Biere; also NL, CH                    | Controls T-Mobile US             | Yes / managed K8s (CCE)          | Yes, pgvector              | T4 to H200                      | Yes, from €1,000 a month minimum                                                    | €169 (s7n.xlarge.2 on demand)        | No, businesses only |
| noris network | Founders                                        | No            | not confirmed                                     | None found                       | Enterprise, custom               | not confirmed              | not confirmed                   | not confirmed                                                                       | not public                           | not confirmed       |

## Jurisdiction

The CLOUD Act reasoning in [swiss-hosting.md](swiss-hosting.md#jurisdiction) applies here too: it reaches a provider only if US courts have personal jurisdiction over it, which depends on its US contacts. German providers add two points:

- **GDPR and German law apply to all of them.** Each contract names German law and a German court: Gunzenhausen for Hetzner ([terms](https://www.hetzner.com/legal/terms-and-conditions), § 14), Stuttgart for STACKIT ([terms](https://stackit.com/de/asset/download/34542/file/Nutzungsbedingungen_STACKIT_Cloud.pdf), § 21.4).
- **A US subsidiary is a stronger US contact than a US-listed parent.** Hetzner, IONOS and Telekom run their own US companies. Whether that lets a US court order the German parent to hand over data stored in Germany is not confirmed. STACKIT has no US company of its own, but a sister company in its group does.

## 1. Hetzner (Gunzenhausen)

- **Owner:** Hetzner Online GmbH, Gunzenhausen, register court Ansbach HRB 6089. Founder Martin Hetzner is one of three managing directors ([legal notice](https://www.hetzner.com/legal/legal-notice)). Founded in 1997 ([about](https://www.hetzner.com/unternehmen/ueber-uns/)). The shareholders are not public in the sources checked (not confirmed). No outside investor was found.
- **Data centers:** Hetzner owns and runs data center parks in Nuremberg and Falkenstein (Germany) and Helsinki (Finland). In Ashburn, Hillsboro and Singapore it rents colocation space ([locations](https://docs.hetzner.com/cloud/general/locations/)). You pin a VM to Germany by choosing `nbg1` or `fsn1`.
- **US entity:** "Our subsidiaries, Hetzner US LLC and Hetzner Singapore Pte. Ltd., provide data center services". The contract partner stays Hetzner Online GmbH, and customer master data is not shared with the US company. "Authorities from the USA or Singapore have no direct access to the contents of your server data stored within the EU" ([data protection](https://docs.hetzner.com/general/company-and-policy/data-protection-at-hetzner)). It does not mention the CLOUD Act.
- **Compute:** Cost-Optimized CX33, 4 vCPU / 8 GB / 80 GB NVMe, 20 TB traffic, €8.99 a month or €0.0144 an hour, excl. VAT, in Nuremberg and Helsinki; Falkenstein for CX33 not confirmed ([cost-optimized](https://www.hetzner.com/cloud/cost-optimized)). Regular Performance CPX32 (4 vCPU / 8 GB / 160 GB) costs €35.99 in Nuremberg ([regular performance](https://www.hetzner.com/cloud/regular-performance)). On the check date every plan's order button read "This product is currently unavailable. Please check back later." Whether that is a stock shortage or a page quirk is not confirmed.
- **Kubernetes and Postgres:** no managed Kubernetes and no managed Postgres. A Hetzner blog post calls Kubernetes on Hetzner Cloud "not a managed product" ([blog](https://www.hetzner.com/de/blog/production-ready-kubernetes-auf-hetzner-cloud-ccm-csi-und-das-open-source-oekosystem-richtig-nutzen/)). Postgres runs in Compose on the VM, as today.
- **GPU:** dedicated servers only. GEX45 with an RTX PRO 4000 (24 GB) costs €214 a month plus €209 setup, in Helsinki only. GEX131 (RTX PRO 6000, 96 GB) from €1,499 is the only one in Falkenstein ([GPU servers](https://www.hetzner.com/dedicated-rootserver/matrix-gpu/)).
- **Hosted models:** the Inference API launched on 1 December 2026, with "no base fee or minimum spend" ([press release](https://www.hetzner.com/pressroom/taking-control-of-ai-hetzner-introduces-its-own-inference-api/)). EUR per MTok, excl. VAT, in / out: GLM 5.3 Flash 0.10 / 0.40, GLM 5.3 0.63 / 2.52, Bienenelfe 1 (`Aleph-Alpha/Bienenelfe-1`, the version before Aleph Alpha's current 1.1) 0.07 / 0.28, Qwen4 35B 0.055 / 0.33, BGE-M3 embeddings 0.01. "We do not store chat histories or generated output", and data is not used for training. Each token has a spending cap, €10 by default ([Inference API](https://www.hetzner.com/ai/inference-api/)). Bienenelfe 1 is Aleph Alpha's model under Apache 2.0 ([models](https://docs.hetzner.com/ai/inference-api/models/models-and-licences)).
- **API:** OpenAI- and Anthropic-compatible: `/v1/models`, `/v1/chat/completions`, `/v1/responses`, `/v1/embeddings` at `https://inference.hetzner.com/v1` ([compatibility](https://docs.hetzner.com/ai/inference-api/api-usage/compatibility)). So the Spring AI OpenAI starter should work with a new base URL. Not tested.
- **Inference location:** "Germany and Finland" ([data protection](https://docs.hetzner.com/general/company-and-policy/data-protection-at-hetzner)). There is no option to pin it to Germany.
- **Sign-up:** self-serve. The terms give a 14-day cancellation right (§ 12.1) and set German law (§ 14.1), so consumers are covered ([terms](https://www.hetzner.com/legal/terms-and-conditions)).

## 2. STACKIT (Bad Friedrichshall)

- **Owner:** Schwarz Digits Cloud GmbH & Co. KG, register court Stuttgart HRA 741347, part of Schwarz Digits ([imprint](https://stackit.com/en/imprint)). Schwarz Digits is one of the business areas of Schwarz Group, next to Lidl and Kaufland. Schwarz Unternehmenstreuhand KG acts as the group's supervisory board ([sustainability report FY2025](https://gruppe.schwarz/en/asset/download/59222/file/SustainabilityReport_FY2025_companies-of-Schwarz-Group.pdf)). The group is privately held. That the Dieter Schwarz Stiftung sits at the top is reported by the press (secondary); the exact split is not public.
- **US ties:** the same report lists Lidl US, LLC among Lidl's national companies. STACKIT itself has no US company or US region found.
- **Data centers:** "STACKIT hosts all regions exclusively in Germany (`eu01`) and Austria (`eu02`)". You pin to Germany by choosing `eu01` ([regions](https://docs.stackit.cloud/platform/regions/)).
- **Compute:** c1.3 (4 vCPU / 8 GB, Intel) €0.1379 an hour, €99.29 per 30 days in `eu01`. g1.2 (2 vCPU / 8 GB) €54.59. Block storage Premium-Capacity €0.07 per GB a month, so 50 GB adds about €3.50. Prices are net ([price list 1.0.47, 15 Dec 2026](https://stackit.com/en/asset/download/37788/file/STACKIT_price_list.pdf.pdf?version=37)).
- **Kubernetes:** SKE cluster management €71.71 a month per cluster, plus nodes (same price list).
- **Postgres:** PostgreSQL Flex, smallest single instance (2 vCPU / 4 GB) €90.71 a month plus storage (same price list). `vector` (pgvector) is supported for PostgreSQL 14 to 18 ([extensions](https://docs.stackit.cloud/products/databases/postgresql-flex/reference/supported-extensions/)).
- **GPU:** in `eu01`, from €1,254.89 a month (n2.14d.g1) (same price list).
- **Hosted models:** see [llm-providers.md](llm-providers.md#6-german-hosters-of-open-models). Runs in `eu01`, with an OpenAI-compatible base URL.
- **Sign-up:** only for customers who are "Unternehmer im Sinne des § 14 BGB" (businesses, freelancers included), aged 18 or over (§ 1.2). There is "kein Anspruch" (no right) to be accepted (§ 2.1), and registration needs a VAT ID (§ 2.2) ([terms 1.3.3](https://stackit.com/de/asset/download/34542/file/Nutzungsbedingungen_STACKIT_Cloud.pdf)). A freelancer or sole trader qualifies. A private person does not.

## 3. IONOS (Montabaur)

- **Owner:** IONOS Group SE, listed in Frankfurt (MDAX). As of 30 June 2026: United Internet 63.8 %, Helikon 6.1 %, Wellington 3.0 %, own shares 3.8 %, free float 23.3 % ([share details](https://www.ionos-group.com/investor-relations/share/details-on-the-share.html)).
- **Data centers:** Germany (two in Frankfurt, one in Berlin), plus Las Vegas, Newark, Lenexa (US), London, Worcester (UK), Logroño (ES) and Paris ([data centers](https://cloud.ionos.com/data-centers)). VPS can be ordered in Berlin or Frankfurt ([press release 2023](https://www.ionos.de/newsroom/news/ionos-vps-auf-neuer-plattform-mehr-performance-und-besseres-preis-leistungsverhaeltnis/)).
- **US ties:** US data centers, and US products are sold by "IONOS Cloud USA Inc." ([US price page](https://cloud.ionos.com/prices)).
- **VPS (consumers):** VPS L+ with 4 vCores / 8 GB / 240 GB NVMe costs €22 a month incl. VAT (€18.49 net), plus €10 setup, monthly cancellable. Offers are time-limited ([VPS](https://www.ionos.de/server/vps)). The consumer terms include the statutory withdrawal right ([terms](https://www.ionos.de/terms-gtc/terms/)).
- **IONOS Cloud (business only):** Compute Engine, managed Kubernetes, DBaaS PostgreSQL, GPU VMs and the AI Model Hub. "richtet sich ausschließlich an Gewerbetreibende, nicht an Endverbraucher" (for businesses only, not consumers). Prices are net ([prices](https://cloud.ionos.de/preise)).
- **Postgres:** DBaaS PostgreSQL 14 to 18 ([overview](https://docs.ionos.com/cloud/databases/postgresql/overview)), with `vector` 0.8 ([extensions](https://docs.ionos.com/cloud/databases/postgresql/overview/activate-extensions)).
- **Hosted models:** see [llm-providers.md](llm-providers.md#6-german-hosters-of-open-models), which quotes the US page in USD. New since then: Qwen3-Coder-Next and a reranker. Inference runs in Germany ([data handling](https://docs.ionos.com/cloud/ai/ai-model-hub/governance-and-compliance/data-handling)).

## 4. T Cloud Public (Deutsche Telekom)

- **Owner:** Deutsche Telekom AG. As of 30 September 2026: free float 71.41 %, Federal Republic 14.22 %, KfW 14.37 % ([shareholder structure](https://www.telekom.com/en/investor-relations/share/shareholder-structure)). The cloud is sold by T-Systems International GmbH and Telekom Deutschland GmbH. It was called Open Telekom Cloud until Q1 2026 ([facts](https://www.t-cloud-public.com/en/facts)).
- **US ties:** Telekom holds 45.5 % of T-Mobile US as of 30 June 2026 ([Q2 2026 report](https://report.telekom.com/interim-report-q2-2026/notes/significant-events-and-transactions/other-transactions-that-had-no-effect-on-the-composition-of-the-group.html)) and could exercise 54.5 % of the votes on 31 March 2026 ([Q1 2026 report](https://report.telekom.com/interim-report-q1-2026/financial-statements/significant-events-and-transactions/other-transactions-that-had-no-effect-on-the-composition-of-the-group.html)). That is the strongest US contact in this list.
- **Data centers:** region `eu-de` in Magdeburg and Biere, `eu-nl` in the Netherlands, and a separate Swiss T Cloud Public ([data centers](https://www.t-cloud-public.com/en/data-security-gdpr-cloud/data-centers)). You pin to Germany by choosing `eu-de`.
- **Compute:** s7n.xlarge.2 (4 vCPU / 8 GB) €0.231734 an hour on demand in `eu-de`, about €169 a month. Reserved packages are cheaper; the table lists €103.26 for one of them, but which term the column means is not confirmed. Disk is extra ([service description, 18 Nov 2026](https://www.t-cloud-public.com/_Resources/Persistent/9/5/5/7/9557d3f59a3450db4a8a39d69077ab0b6c5b41c8/t-cloud-public-servicedescription.pdf)). The same document lists managed Kubernetes (CCE), RDS for PostgreSQL and GPU flavors from NVIDIA T4 to H200.
- **Postgres:** RDS for PostgreSQL supports pgvector ([docs](https://docs.otc.t-systems.com/relational-database-service/umn/working_with_rds_for_postgresql/plugin_management/using_pgvector.html)).
- **Hosted models:** T-Systems AI Foundation Services, endpoint `https://llm-server.ai.t-systems.net/v1`. Open models on T Cloud in Germany include GPT-OSS 120B, Mistral Small 4, Gemma 4, Qwen and embedding models (BGE-M3, Qwen3 Embedding 8B, Jina Embeddings v2 Base DE). Some models run on Azure or GCP instead ([plans](https://docs.llmhub.t-systems.net/plans/)). Each plan has a monthly minimum, from €1,000 (Essential). Example: GPT-OSS 120B €0.20 / €0.65 per MTok ([pricing](https://ai.t-systems.net/en/pricing)). Whether the API is OpenAI-compatible is not stated on these pages (not confirmed).
- **Sign-up:** the terms are for customers who are "not a consumer as defined in § 13" BGB ([GTC](https://www.t-cloud-public.com/_Resources/Persistent/b/7/6/2/b7629464fb07dac693f15370c0738b66abd4520c/Allgemeine%20Gescha%CC%88ftsbedingungen%20IT-Leistungen%2022.05.2026%20TDG_EN.pdf)). A €250 starting credit is offered ([price calculator](https://www.t-cloud-public.com/en/prices/price-calculator)).

## 5. noris network (Nuremberg)

- **Owner:** noris says all shares "are still exclusively held by the company founders" ([about us](https://noris.de/en/company/about-us); read through a search excerpt, the page did not load).
- **Offer:** a VMware-based enterprise public cloud with a self-service portal, billed in "Cloud Points" ([public cloud](https://www.noris.de/en/it-services/cloud-services/iaas/noris-public-cloud/), [Cloud Points](https://www.noris.de/en/it-services/cloud-services/cloud-points/)). No public VM prices, managed Postgres, GPU or model API were found. Data center locations and individual sign-up are not confirmed.

## Excluded

- **netcup** (Karlsruhe): part of the Austrian Anexia group since 2016 ([about netcup](https://netcup.com/en/about-netcup)). Foreign-owned.
- **gridscale** (Cologne): acquired by OVHcloud in September 2023 ([OVHcloud](https://corporate.ovhcloud.com/en/newsroom/news/closing-gridscale-acquisition/)). French-owned.
- **plusserver** (Cologne): bought by BC Partners, a British private-equity firm, in 2017 ([BC Partners](https://www.bcpartners.com/?p=1496)). The current owner is not confirmed, but no change was found.
- **Contabo** (Munich): majority owned by US-based KKR since 2022 ([KKR](https://www.kkr.com/content/dam/kkr/country-sites/de/press-release/20220608-pressemitteilung-kkr-erwirbt-mehrheitsbeteiligung-am-globalen-cloud-infrastruktur-und-hosting-anbieter-contabo.pdf)). It also runs its own US data center ([Haynes Boone](https://www.haynesboone.com/news/press-releases/haynes-boone-advises-contabo-on-u-s-data-center-expansion), secondary).
- **OVHcloud, Scaleway:** French, with German sites at most. Out of scope for a German-owned provider.

## Recommendation

**Host on Hetzner if an individual signs up. Use STACKIT if Poligent runs under a business.**

- **VM:** Hetzner CX33 (4 vCPU / 8 GB / 80 GB) in Nuremberg, running the Compose stack as today, Postgres and Ollama included. €8.99 a month, €10.70 with VAT. If CX33 stays unavailable, CPX32 costs €35.99. Whether 8 GB is enough for the whole stack is not measured.
- **Embeddings:** stay local with `snowflake-arctic-embed2` ([ADR 0011](../adr/0011-local-embeddings.md)). Hetzner's BGE-M3 at €0.01 per MTok is a cheap fallback, but it scores about 15 points lower on LegalQuAD ([local-embeddings.md](local-embeddings.md)).
- **Chat:** Hetzner Inference API through the Spring AI OpenAI starter with base URL `https://inference.hetzner.com/v1`. Candidates for the Relevance eval: Qwen4 35B, Bienenelfe 1 and GLM 5.3 Flash. At an assumed 1 MTok in and 0.2 MTok out a month, they cost €0.12, €0.13 and €0.18. Choosing the model is out of scope.
- **Small setup in total:** about €9 a month plus chat calls, before VAT.
- **Caveats:** inference may run in Finland, which is still EU and Hetzner's own data center. Hetzner US LLC is a US contact (see Jurisdiction). The API is two weeks old.
- **Business route:** STACKIT `eu01` with c1.3 and SKE or Compose, PostgreSQL Flex with pgvector if wanted, and STACKIT models. About €103 a month for the VM, about €194 plus database storage with managed Postgres. Only German and Austrian regions, no own US company.

## Comparison with the Swiss option

|                        | Hetzner (Germany)                    | Infomaniak (Switzerland)               |
| ---------------------- | ------------------------------------ | -------------------------------------- |
| VM 4 vCPU / 8 GB       | €8.99 (80 GB)                        | CHF 16.10, CHF 19.62 from 2027 (50 GB) |
| Chat API, OpenAI-style | Yes, from €0.055 / €0.33 per MTok    | Yes, Mistral Small 4, Apertus          |
| Model location         | Germany or Finland, own data centers | Switzerland only                       |
| Law                    | German law, GDPR                     | Swiss law                              |
| US ties                | Hetzner US LLC subsidiary            | None found                             |
| Individual sign-up     | Yes                                  | Yes, card and phone                    |

Sources for Infomaniak: [swiss-hosting.md](swiss-hosting.md#1-infomaniak-geneva).

- **Price:** Hetzner's VM costs about half of Infomaniak's. For the chat calls, both cost cents a month at this volume.
- **Jurisdiction:** Infomaniak keeps data out of EU and German law and has no US company. Hetzner keeps data in the EU, under GDPR, but has a US subsidiary. If the aim is the least US exposure, Infomaniak stays ahead.
- **Fit:** both run the Compose stack unchanged on one VM and both serve chat through the Spring AI OpenAI starter. Switching between them means changing the host and the base URL.
