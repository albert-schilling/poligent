# Swiss-owned hosting for Poligent

Checked on 2026-12-17. The question: which Swiss-owned cloud can run the whole Compose stack, plus an open embedding model and an open chat model, outside German and US jurisdiction? Prices are list prices without VAT unless stated. Swiss VAT is 8.1 % ([ESTV](https://www.estv.admin.ch/de/mwst-steuersaetze-schweiz)). A month is 730 hours unless the provider says otherwise.

## Summary

- **Infomaniak** fits best. A Swiss foundation holds 63.3 % of the votes. It runs its own data centers, only in Switzerland. A 4 vCPU / 8 GB / 50 GB VM costs CHF 16.10 a month, CHF 19.62 from January 2027. It also hosts open chat and embedding models (Apertus, Mistral Small 4, Gemma 4, Qwen3-Embedding-8B) through an OpenAI-style API in Switzerland. Self-serve with a card and phone number.
- **cloudscale** is Swiss, independent and developer-friendly, in two Swiss data centers, but it hosts no models and the same VM costs about CHF 111 a month.
- **Safe Swiss Cloud** and **EveryWare** host many open models (Apertus, BGE-M3, gpt-oss) through OpenAI-style APIs in Switzerland. Both target companies. Safe Swiss Cloud charges at least CHF 95 a month for its API. EveryWare publishes no model prices.
- **Exoscale** is not Swiss-owned: it belongs to A1 Digital, part of Telekom Austria, which América Movil controls. Its per-token models run only in Vienna.
- **Swisscom** (51 % Swiss Confederation) offers Apertus to business customers only.
- **Public AI** routes requests across partners in several countries, AWS among them. It is not an option for Swiss-only hosting.
- No provider in this list has a US-incorporated parent. Exoscale's ultimate parent is listed on the NYSE, which is a grey zone (see Jurisdiction). The CLOUD Act reaches a provider only if US courts have personal jurisdiction over it.

## Comparison

| Provider         | Owner                                            | Foreign-owned          | Data centers                                      | CLOUD Act exposure                | VM / Kubernetes                   | GPU                           | Hosted open models, OpenAI API                                   | VM 4 vCPU / 8 GB / ~50 GB, per month | Individual sign-up                  |
| ---------------- | ------------------------------------------------ | ---------------------- | ------------------------------------------------- | --------------------------------- | --------------------------------- | ----------------------------- | ---------------------------------------------------------------- | ------------------------------------ | ----------------------------------- |
| Infomaniak       | Infomaniak Foundation (63.3 % votes), SIX-listed | No                     | Own, Switzerland only                             | No US parent or subsidiary found  | Yes / managed K8s, free tier      | A100, L40S, L4, A2, T4        | Yes: Apertus, Mistral Small 4, Gemma 4, Qwen; Qwen3-Embedding-8B | CHF 16.10 (CHF 19.62 from 2027)      | Yes, card and phone                 |
| cloudscale       | Not public; Cyberlink AG holds 40 %              | No                     | Lupfig (AG), Rümlang (ZH), colocation             | No US parent found                | Yes / no managed K8s (partners)   | RTX PRO 6000, from CHF 4.10/h | No                                                               | CHF 111 (Flex-8-4 + 40 GB)           | Yes, prepaid credit, CHF 10 minimum |
| Safe Swiss Cloud | Safe Swiss Cloud AG, "100% Swiss owned"          | No (self-description)  | "2 company data centres", Switzerland             | not confirmed                     | Yes / managed OpenShift           | Yes                           | Yes: 25+ models incl. Apertus, BGE-M3, Qwen3-Embedding-4B        | CHF 61.50 (2020 price list)          | not confirmed, targets companies    |
| EveryWare        | ELCA Group (Swiss)                               | No (self-description)  | Two own sites, greater Zurich                     | not confirmed                     | Yes / managed K8s                 | Yes (GPU as a Service)        | Yes: Apertus 70B, gpt-oss-120b, BGE-M3; no public price          | CHF 154.51 (e1c.xlarge, 120 GB)      | not confirmed, targets companies    |
| Exoscale         | A1 Digital → Telekom Austria → America Movil     | Yes (Austria / Mexico) | Geneva, Zurich (Equinix), plus AT, DE, BG, HR, ES | Parent NYSE-listed; not confirmed | Yes / managed K8s (SKS), Postgres | Yes, some in CH zones         | Per token only in Vienna (AT-VIE-2)                              | EUR 73 (Large + 50 GB)               | Yes, company optional               |
| Swisscom         | Swiss Confederation, 51 %                        | No                     | not checked                                       | not confirmed                     | Enterprise only                   | not checked                   | Apertus for business customers; no public price                  | not public                           | No                                  |
| Flow Swiss       | Sonio Group (Swiss)                              | No                     | not confirmed                                     | not confirmed                     | Yes / managed K8s from CHF 190    | No                            | No                                                               | CHF 180 (b1.4x8, 200 GB)             | not confirmed                       |

## Jurisdiction

- The CLOUD Act makes a provider disclose data "regardless of whether" it is stored inside or outside the US ([18 U.S.C. § 2713](https://www.law.cornell.edu/uscode/text/18/2713)).
- It reaches only providers over which US courts have personal jurisdiction. The Justice Department says this is fact-specific, depends on the company's contacts with the US, and is "not limited to U.S. corporations" ([DOJ white paper](https://www.justice.gov/d9/pages/attachments/2019/04/10/doj_cloud_act_white_paper_2019_04_10.pdf)). So a Swiss provider with no US business is out of reach in practice. A provider with US customers, offices or a US-listed parent is a grey zone.
- Two cases are worth noting. Exoscale's ultimate parent América Movil is listed on the NYSE ([A1 share page](https://a1.group/en/share)). Whether that lets US courts reach Exoscale is not confirmed. cloudscale's Rümlang site and Exoscale's Swiss zones sit in buildings run by NTT and Equinix ([cloudscale data centers](https://www.cloudscale.ch/en/datacenter), [Exoscale zones](https://www.exoscale.com/datacenters/)). The operator of the building does not run the servers, so it is a physical, not a legal, access point.

## 1. Infomaniak (Geneva)

- **Owner:** The Infomaniak Foundation, a Swiss public-benefit foundation under Geneva cantonal oversight, holds all class A shares: 63.3 % of the votes for 14.7 % of the capital. The listed company is Infomaniak SA (formerly Perrot Duval Holding SA). Only class B shares trade on SIX ([governance](https://www.infomaniak.com/en/investors/corporate-governance)).
- **Data centers:** "We own and operate all of our data centers, all of which are located exclusively in Switzerland" ([data centers](https://www.infomaniak.com/en/infrastructures/datacenters)). "All our staff and infrastructure are based in Switzerland" ([prices](https://www.infomaniak.com/en/hosting/public-cloud/prices)).
- **Compute:** Public Cloud (OpenStack). The page compares a 4 CPU / 8 GB / 50 GB instance at CHF 16.10 a month. Prices rise on 1 January 2027: `a4_ram8_disk50_perf1` goes from CHF 0.02204 to CHF 0.02687 an hour, about CHF 19.62 a month. Instances with 16 GB or more roughly triple ([2027 price FAQ](https://www.infomaniak.com/en/support/faq/2944/verstandnis-der-preisanderung-ab-dem-1-januar-2027-public-cloud)). Bandwidth is free. Billing is hourly, by credit card only. Prices exclude VAT ([prices](https://www.infomaniak.com/en/hosting/public-cloud/prices)).
- **Kubernetes:** managed, with a free shared control plane and no SLA ([Kubernetes](https://www.infomaniak.com/en/hosting/public-cloud/kubernetes)).
- **Postgres:** the managed Database Service lists PostgreSQL as "Available soon" ([Database Service](https://www.infomaniak.com/en/hosting/public-cloud/database)). Until then Postgres runs in Compose on the VM, as today.
- **GPU:** A100, L40S, L4, A2 and T4 instances ([prices](https://www.infomaniak.com/en/hosting/public-cloud/prices)). An L4 with 4 vCPU / 8 GB costs CHF 0.28240 an hour, CHF 0.41765 from 2027, so about CHF 206 or 305 a month ([2027 price FAQ](https://www.infomaniak.com/en/support/faq/2944/verstandnis-der-preisanderung-ab-dem-1-januar-2027-public-cloud)).
- **Hosted models (CHF per MTok, in / out):** Apertus v1.5 70B 0.70 / 2.50, Mistral Small 4 0.20 / 0.75, Gemma 4 31B 0.20 / 0.40, Qwen3.8 27B 0.40 / 3.00, Kimi K2.6 0.60 / 3.00, Qwen3.5 397B 0.80 / 3.60. Embeddings: Qwen3-Embedding-8B 0.07, BGE Multilingual Gemma2 0.065. Rerankers: bge-reranker-v2-m3 0.01. 1M free credits. Prices exclude VAT ([AI prices](https://www.infomaniak.com/en/hosting/ai-services/prices)).
- **API:** "OpenAI-compatible APIs". Models run in Infomaniak's Swiss data centers. Queries "are neither recorded nor used to train models" ([AI services](https://www.infomaniak.com/en/hosting/ai-services)). The path is `api.infomaniak.com/1/ai/{product_id}/openai/v1/...` ([API reference](https://developer.infomaniak.com/docs/api/post/1/ai/%7Bproduct_id%7D/openai/v1/embeddings)). That `{product_id}` sits inside the base URL, which Spring AI's `base-url` should accept. Not tested.
- **Sign-up:** A phone number and a credit card; a CHF 20 pre-authorization ([prices FAQ](https://www.infomaniak.com/en/hosting/public-cloud/prices)). Nothing restricts it to companies.

## 2. cloudscale (Zurich)

- **Owner:** cloudscale.ch AG, founded in 2014 ([10 years](https://www.cloudscale.ch/en/news/2024/09/30/10-years-of-cloudscale)). Cyberlink AG, a Swiss ICT firm, took a 40 % stake in December 2024 ([Cyberlink](https://www.cyberlink.ch/en/cloud/openstack-cloudscale)). Who holds the other 60 % is not public (not confirmed).
- **Data centers:** Lupfig (AG), run by Green Datacenter AG, and Rümlang (ZH), run by NTT ([data centers](https://www.cloudscale.ch/en/datacenter)). "Operating our infrastructure exclusively in Switzerland" ([about](https://www.cloudscale.ch/en/about)).
- **Compute:** Flex-8-4 (8 GB, 4 shared vCPU, 10 GB) costs CHF 3.30 a day, CHF 99 per 30 days. Extra SSD is CHF 0.30 per GB per 30 days, so 40 GB more adds CHF 12. Memory-optimized Flex-8-2 (2 vCPU) costs CHF 66 per 30 days ([pricing](https://www.cloudscale.ch/en/pricing)). The 30-day unit for SSD comes from the page's own price data. The rendered table labels it "per 24 hours".
- **Kubernetes and Postgres:** no own managed service. CSI driver and Cluster API support. Managed Kubernetes and PostgreSQL come from partners such as VSHN and ONZACK ([marketplace](https://www.cloudscale.ch/en/marketplace)).
- **GPU:** RTX PRO 6000 Max-Q with 96 GB, "from less than 4.10 CHF per hour" ([GPU](https://www.cloudscale.ch/en/gpu)). GPU prices rose for servers created from 1 September 2026 ([news](https://www.cloudscale.ch/en/news)).
- **Hosted models:** none.
- **Sign-up:** self-serve by email. Prepaid credit, CHF 10 minimum, by card, PayPal or TWINT. Swiss and EU customers pay VAT when buying credit ([pricing](https://www.cloudscale.ch/en/pricing)).

## 3. Safe Swiss Cloud

- **Owner:** Safe Swiss Cloud AG, "100% Swiss owned", founded in 2013. "2 company data centres", data "hosted 100% in Switzerland" ([home](https://safeswisscloud.com/en/)). Shareholders not confirmed.
- **Compute:** Open Cloud (OpenStack) at CHF 3.50 per vCPU and CHF 5.50 per GB RAM a month, so 4 vCPU / 8 GB is CHF 58, plus CHF 0.07 per GB of standard storage. Managed OpenShift from CHF 660 a month. The page says "Prices last updated on 17 September 2020". VAT excluded ([pricing](https://safeswisscloud.com/en/pricing/)).
- **Hosted models (CHF per MTok in Switzerland, EUR elsewhere; in / out):** Apertus v1.5 70B 0.712 / 2.553, gpt-oss-120b 0.133 / 0.531, Gemma 4 31B 0.136 / 0.374, DeepSeek V4 Flash 0.168 / 0.451. Embeddings: bge-m3 0.496, granite-emb-278m 0.089, qwen3-embedding-4b 0.02. "OpenAI API compatible". Minimum CHF 95 a month (EUR 100 outside Switzerland) ([Private AI pricing](https://safeswisscloud.com/en/private-ai/private-ai-pricing/)).
- **Sign-up:** not stated. The pages target organisations and offer a briefing and contact form.

## 4. EveryWare (Zurich)

- **Owner:** EveryWare AG and EveryWare Cloud & IT SA, "both part of the ELCA Group" ([legal notice](https://everyware.ch/en/legal-notice)). ELCA calls itself an "independent Swiss IT service provider", founded in 1968 ([ELCA](https://www.elca.ch/en/about-us)). Its shareholders are not confirmed.
- **Data centers:** own, at two sites in the greater Zurich area ([data center](https://everyware.ch/en/datacenter-network/datacenter)).
- **Compute:** e1c.xlarge (4 vCPU, 8 GB, 120 GB) CHF 154.51 a month on demand. e1.large (2 vCPU, 8 GB) CHF 111.71. Up to 50 % off with a 1- or 3-year commitment. VAT excluded. Managed Kubernetes is listed ([prices](https://everyware.ch/en/cloud-services/open-cloud/prices)).
- **Hosted models:** Model as a Service with an "OpenAI-compatible REST API". Inference and storage in Switzerland, "in accordance with Swiss law". No prompts stored. Models include Apertus 70B, gpt-oss-120b, Gemma 4 31B, BGE-M3 and Granite Embedding 278M. Token-based billing, but no public prices ([MaaS](https://everyware.ch/en/sovereign-cloud/sovereign-ai-services/model-as-a-service)).
- **Sign-up:** the MaaS page addresses "companies". Individual sign-up is not confirmed.

## 5. Exoscale (Lausanne)

- **Owner:** Exoscale is a trademark of Akenes SA, founded in 2011 in Switzerland. "Exoscale is a member of A1 Digital International GmbH & Co KG" ([about](https://www.exoscale.com/about/)). A1 Digital belongs to Telekom Austria (A1 Group). Its core shareholders are América Movil and the Austrian state holding ÖBAG. América Movil is listed on the Mexican Stock Exchange and the NYSE ([A1 share page](https://a1.group/en/share)). The 2022 annual report gives América Movil 51 % and ÖBAG 28.42 % ([A1 annual report 2022](https://cdn1.a1.group/final/en/media/pdf/A1_Financial_Report_2022_EN.pdf), read through a search excerpt). The share page lists holding notices from 2023, so the current split is not confirmed. **Foreign-owned.**
- **Data centers:** Geneva (CH-GVA-2) and Zurich (CH-DK-2) in Equinix facilities, plus Vienna, Frankfurt, Munich, Sofia and Zagreb ([zones](https://www.exoscale.com/datacenters/)). The about page also names Spain ([about](https://www.exoscale.com/about/)).
- **Compute:** Standard Large (8 GB, 4 cores) EUR 0.09333 an hour. Local SSD EUR 0.00014 per GiB-hour. That is about EUR 73 a month with 50 GiB. Managed PostgreSQL from EUR 0.05811 an hour (Hobbyist-2), about EUR 42 a month. SKS Starter cluster free. Prices exclude tax. CHF prices are also offered ([pricing](https://www.exoscale.com/pricing/)).
- **GPU:** several types, some in CH-GVA-2 and CH-DK-2 ([GPU](https://www.exoscale.com/gpu/)).
- **Hosted models:** On-Demand Inference (Qwen4-35B-A3B EUR 0.09 / 0.40, Qwen3-Embedding-8B 0.09) runs only in AT-VIE-2, as a public preview. Dedicated Inference is "OpenAI-compatible" on dedicated GPUs from EUR 1.05 an hour ([pricing](https://www.exoscale.com/pricing/)). Its Swiss zones are not confirmed.
- **Sign-up:** self-serve. Registering "as a Company" is optional ([quick start](https://community.exoscale.com/platform/quick-start/)).

## 6. Others

- **Swisscom:** 51 % Swiss Confederation ([shares](https://www.swisscom.ch/en/about/investors/shares.html)). Apertus is open to "Swisscom business customers" on its Swiss AI Platform ([Apertus news](https://www.swisscom.ch/en/about/news/2025/09/02-apertus.html)). No public per-token price was found.
- **Flow Swiss:** founded 2009, part of the Swiss Sonio Group since 2024 ([about](https://flow.swiss/about-us)). b1.4x8 (4 vCPU, 8 GB, 200 GB) CHF 180 a month, VAT excluded ([compute pricing](https://doc.flow.swiss/platform/pricing/compute)). No GPU or model API found.
- **Public AI:** "a deployment layer that runs on compute from public and private partners around the world", with "global load-balancing" across countries ([utility](https://publicai.co/utility)). AWS is one partner ([Public AI and AWS](https://publicai.co/stories/amazon-intel)). Not Swiss-only.
- **Nine, Hostpoint, Green:** not checked in depth. Nine has managed Kubernetes but no model API was found.

## Recommendation

**Host on Infomaniak.** One Swiss provider covers the VM and the chat model:

- **VM:** one Public Cloud instance with 4 vCPU / 8 GB / 50 GB, running the Compose stack as today, Postgres and Ollama included. About CHF 20 a month from 2027, plus VAT. Whether 8 GB is enough for the backend, Postgres, Ollama and the Grafana stack is not measured. The 16 GB size triples in price in 2027, so measure before sizing up.
- **Small setup in total:** the VM at about CHF 20 a month plus chat calls. At an assumed 1 MTok in and 0.2 MTok out a month, Mistral Small 4 adds CHF 0.35 and Apertus 70B CHF 1.20. Postgres runs on the VM at no extra cost. Before VAT.
- **Embeddings:** stay local with `snowflake-arctic-embed2` in Ollama ([ADR 0011](../adr/0011-local-embeddings.md)). No hosted model needed. Infomaniak's Qwen3-Embedding-8B at CHF 0.07 per MTok is the fallback if the CPU is too slow.
- **Chat:** Infomaniak AI Services through the Spring AI OpenAI starter with a new base URL. Candidates for the Relevance eval: Mistral Small 4 (CHF 0.20 / 0.75) and Apertus 70B (CHF 0.70 / 2.50). Choosing the model is out of scope.
- **Fallback:** cloudscale for the VM if Infomaniak's price rises or its foundation structure changes, with Safe Swiss Cloud or EveryWare for models. Avoid Exoscale if the goal is Swiss ownership.

## Changes to ADR 0004

ADR 0004 says everything runs in local Docker containers and only the LLM call leaves the machine. With Swiss hosting it would change like this:

- **Title and decision:** "local" becomes "on one VM at Infomaniak in Switzerland". The Compose stack moves to that VM unchanged, with Postgres, Ollama and the observability stack.
- **Outside services:** the DIP API (data source only) and the chat model at Infomaniak AI Services in Switzerland. Embeddings stay on the VM.
- **Telemetry:** still no cloud telemetry. Traces and logs stay on the VM, which now sits in a Swiss data center.
- **Jurisdiction:** user data (questions, Profiles) is processed under Swiss law by one Swiss-owned provider with no US parent. The privacy notice names Infomaniak as processor for hosting and chat.
- **Consequences:** an Infomaniak account with card; an API key and base URL for the chat model; backups of the Postgres volume, for example to Infomaniak object storage, because managed PostgreSQL is not yet available.
- **Considered options:** cloudscale (Swiss, no models, more expensive), Exoscale (Swiss zones but Austrian and Mexican owners), Safe Swiss Cloud and EveryWare (models, but aimed at companies), and the EU route in [llm-providers.md](llm-providers.md).
