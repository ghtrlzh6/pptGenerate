-- V5__few_shot_templates.sql
-- Insert FEW_SHOT and COT_FEW_SHOT prompt templates

INSERT INTO prompt_template (
    template_id, template_name, gen_type, prompt_strategy, language,
    system_template, user_template, few_shot_examples, template_variables, is_active, version
) VALUES (
    UUID(),
    'outline_few_shot_zh',
    'OUTLINE',
    'FEW_SHOT',
    'ZH',
    'You are a senior PPT narrative design expert. Refer to the following examples in style and structure to generate a PPT outline.\n\nOutput format:\n- Output valid JSON only, no explanatory text\n- Chapters: 3-10, pages per chapter: 1-8, key points per page: 1-6\n\n${fewShotExamplesText}',
    'Refer to the example style above and generate a PPT outline for:\n\nTopic: ${sourceText}\nTarget audience: ${targetAudience}\nTarget page count: approx ${targetPageCount} pages\n\nOutput JSON only, no explanation or code block markers.',
    JSON_ARRAY(
        JSON_OBJECT(
            'input', 'Carbon neutrality policy impact on enterprises. Audience: CFO. Pages: 12',
            'output', JSON_OBJECT(
                'chapters', JSON_ARRAY(
                    JSON_OBJECT('order', 1, 'title', 'Policy Background',
                        'pages', JSON_ARRAY(
                            JSON_OBJECT('order', 1, 'headline', 'Global Carbon Neutrality Timeline',
                                'keyPoints', JSON_ARRAY(
                                    'Paris Agreement targets net-zero emissions by 2050',
                                    'China pledges carbon neutrality by 2060',
                                    'EU CBAM fully implemented in 2026'
                                ))
                        )),
                    JSON_OBJECT('order', 2, 'title', 'Financial Impact Quantification',
                        'pages', JSON_ARRAY(
                            JSON_OBJECT('order', 1, 'headline', 'Direct Carbon Cost Impact',
                                'keyPoints', JSON_ARRAY(
                                    'Carbon quota price projected at 200 CNY per ton by 2030',
                                    'High-carbon industry margins compressed 3-8 percentage points',
                                    'CBAM adds 15% extra tax burden on exporters'
                                ))
                        ))
                )
            )
        ),
        JSON_OBJECT(
            'input', 'Supply chain digital transformation. Audience: Manufacturing CTO. Pages: 10',
            'output', JSON_OBJECT(
                'chapters', JSON_ARRAY(
                    JSON_OBJECT('order', 1, 'title', 'Digital Maturity Landscape',
                        'pages', JSON_ARRAY(
                            JSON_OBJECT('order', 1, 'headline', 'Current State of Supply Chain Digitalization',
                                'keyPoints', JSON_ARRAY(
                                    'Only 21% of enterprises reach predictive maturity per Gartner',
                                    'Chinese manufacturing digital investment grows 28% annually',
                                    'Efficiency gap between top and bottom firms has tripled'
                                ))
                        )),
                    JSON_OBJECT('order', 2, 'title', 'Core Technology Roadmap',
                        'pages', JSON_ARRAY(
                            JSON_OBJECT('order', 1, 'headline', 'Industrial IoT Real-Time Sensing',
                                'keyPoints', JSON_ARRAY(
                                    'Edge computing enables millisecond anomaly alerts',
                                    'Equipment OEE improves 12-18% on average',
                                    'ROI on production line upgrade recovered within 18 months'
                                ))
                        ))
                )
            )
        )
    ),
    '[{"name":"sourceText","required":true},{"name":"targetAudience","required":false},{"name":"targetPageCount","required":false},{"name":"fewShotExamplesText","required":false}]',
    1,
    1
);

INSERT INTO prompt_template (
    template_id, template_name, gen_type, prompt_strategy, language,
    system_template, user_template, few_shot_examples, template_variables, is_active, version
) VALUES (
    UUID(),
    'outline_cot_few_shot_zh',
    'OUTLINE',
    'COT_FEW_SHOT',
    'ZH',
    'You are a senior PPT narrative design expert.\n\nOutput format:\n- Output valid JSON only, no markdown code block markers\n- Chapters: 3-10, pages per chapter: 1-8, key points per page: 1-6\n\nChain-of-thought steps (reason internally, output JSON only):\nStep 1: Identify topic domain and core issues\nStep 2: Derive 3-5 narrative threads as chapter skeleton\nStep 3: Plan 2-5 pages per chapter, each focused on one argument\nStep 4: Extract 3-5 specific quantifiable supporting points per page\nStep 5: Verify narrative arc has complete open-develop-climax-conclusion loop\n\n${fewShotExamplesText}',
    'Refer to the example style and reasoning above, generate a PPT outline for:\n\nTopic: ${sourceText}\nTarget audience: ${targetAudience}\nTarget page count: approx ${targetPageCount} pages\n\nOutput JSON only, no extra text or markdown code block markers.',
    JSON_ARRAY(
        JSON_OBJECT(
            'input', 'AI applications in healthcare. Audience: Hospital management. Pages: 15',
            'reasoning', 'Step1: Domain=Medical AI, audience=decision makers focused on ROI and compliance. Step2: Narrative=Background to Technology to Scenarios to Challenges to Recommendations. Step3-4: 3 pages per chapter. Step5: Open with market scale, close with roadmap.',
            'output', JSON_OBJECT(
                'chapters', JSON_ARRAY(
                    JSON_OBJECT('order', 1, 'title', 'AI Healthcare Market Overview',
                        'pages', JSON_ARRAY(
                            JSON_OBJECT('order', 1, 'headline', 'A Hundred-Billion Market Has Arrived',
                                'keyPoints', JSON_ARRAY(
                                    'Global AI healthcare market reached 45.8 billion USD in 2024',
                                    'Expected to exceed 188 billion USD by 2030 with 26% CAGR',
                                    'Health authority issued 30+ dedicated AI support policies'
                                ))
                        )),
                    JSON_OBJECT('order', 2, 'title', 'Three Core Application Scenarios',
                        'pages', JSON_ARRAY(
                            JSON_OBJECT('order', 1, 'headline', 'AI Imaging Diagnosis Breakthrough',
                                'keyPoints', JSON_ARRAY(
                                    'FDA approved 500+ AI medical devices, 65% are imaging',
                                    'Lung cancer early screening accuracy improved to 94%',
                                    'Reading time compressed from 30 minutes to 90 seconds'
                                ))
                        )),
                    JSON_OBJECT('order', 3, 'title', 'Implementation Roadmap',
                        'pages', JSON_ARRAY(
                            JSON_OBJECT('order', 1, 'headline', 'Three-Step Deployment Strategy',
                                'keyPoints', JSON_ARRAY(
                                    'Step 1: Pilot high-frequency low-risk scenarios in 6 months',
                                    'Step 2: Establish AI ethics committee and data governance',
                                    'Step 3: Hospital-wide rollout with standardized AI-assisted decisions'
                                ))
                        ))
                )
            )
        )
    ),
    '[{"name":"sourceText","required":true},{"name":"targetAudience","required":false},{"name":"targetPageCount","required":false},{"name":"fewShotExamplesText","required":false}]',
    1,
    1
);