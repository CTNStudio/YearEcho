# YearEcho sound sources

All paths below are relative to `assets/yearecho/sounds/`. The original chair and legacy files are mono Ogg Vorbis at 44,100 Hz. Their source works are dedicated under [CC0 1.0 Universal](https://creativecommons.org/publicdomain/zero/1.0/), permitting commercial use and adaptation.

## Field recordings for the Lunar New Year mix

These are the source pages and the public high-quality MP3 previews used for editing. Each Freesound page identifies its license as Creative Commons 0 and links to CC0 1.0. Times below are seconds from the beginning of the decoded preview.

| ID | Recording and author | Material | License |
| --- | --- | --- | --- |
| A | [Chinese Firecrackers](https://freesound.org/people/Lenguaverde/sounds/380157/) · Lenguaverde · [preview](https://cdn.freesound.org/previews/380/380157_1441734-hq.mp3) | Beijing, Lunar New Year's Eve, 27 January 2017. A string recorded from a balcony. | CC0 1.0 |
| B | [Firecrackers - Spring Festival - Beijing, China](https://freesound.org/people/Lenguaverde/sounds/381868/) · Lenguaverde · [preview](https://cdn.freesound.org/previews/381/381868_1441734-hq.mp3) | Beijing, 27 January 2017. Individual reports and outdoor reflections, Zoom H2. | CC0 1.0 |
| K | [Big Firecracker](https://freesound.org/people/Kinoton/sounds/414515/) · Kinoton · [preview](https://cdn.freesound.org/previews/414/414515_2247456-hq.mp3) | Distant low boom with long reverberation | CC0 1.0 |
| N | [NYE Burst.wav](https://freesound.org/people/LOVEBURD/sounds/376657/) · LOVEBURD · [preview](https://cdn.freesound.org/previews/376/376657_5735740-hq.mp3) | Aerial rocket burst | CC0 1.0 |
| W | [Firework Single Rocket #1](https://freesound.org/people/Kinoton/sounds/347163/) · Kinoton · [preview](https://cdn.freesound.org/previews/347/347163_2247456-hq.mp3) | Whistling rocket at medium distance | CC0 1.0 |
| J | [whistlingrocket_3.wav](https://freesound.org/people/j1987/sounds/140725/) · j1987 · [preview](https://cdn.freesound.org/previews/140/140725_367313-hq.mp3) | Small whistling rocket | CC0 1.0 |
| F | [firework_rocket_ignition.ogg](https://freesound.org/people/derplayer/sounds/587173/) · derplayer · [preview](https://cdn.freesound.org/previews/587/587173_13123807-hq.mp3) | Rocket ignition and jet | CC0 1.0 |

## Edit sheet

Intervals are source in/out points before speed adjustment. Layers end at the output boundary. Speeds are playback ratios. The mix uses mono fold-down, resampling, subsonic filtering, 35 ms envelope compression, soft saturation, DC removal and raised-cosine edge fades. The decoded Vorbis sample peak ceiling is −0.30 dBFS. Firecracker and shell mixes emphasize the 80–280 Hz pressure wave and 2.1–7.6 kHz crack. RMS is the unweighted full-file level in dBFS, measured after decoding before and after this edit.

| Export | Excerpts and treatment | Length (s) | RMS before → after | License |
| --- | --- | ---: | ---: | --- |
| `firework/chair_ignite.ogg` | F 0.540–1.540 with a decaying B 7.109–7.869 at 0.80× | 1.000 | −18.35 → −11.15 | CC0 1.0 |
| `firework/chair_boost.ogg` | F 1.050–1.470 and K 0.304–0.724 at 1.16×, rapid decay | 0.420 | −18.50 → −11.77 | CC0 1.0 |
| `firework/chair_thrust_1.ogg` | Bed 1 plus overlapping F 0.740–1.990 at 0.64×, low-mid lift | 4.000 | −15.68 → −9.60 | CC0 1.0 |
| `firework/chair_thrust_2.ogg` | Bed 2 plus overlapping F 0.740–1.990 at 0.78×, low-mid lift | 4.000 | −18.41 → −10.42 | CC0 1.0 |
| `firework/chair_overheat.ogg` | Bed 3 plus F 0.350–2.100 at 0.74× from +60 ms, 420 ms jet fade | 3.000 | −18.40 → −10.48 | CC0 1.0 |

The three string variants use only the Beijing string recording. The client layers a large blast on the final report. The chair mixes reuse these CC0 beds from the previous game exports. The two thrust loops stagger the jet at −180, 1080, 2340 and 3600 ms.

- Bed 1 combines [Rocket Engine][engine] by theMinesAreShakin (`rocket_engine.001.wav`, 1–5 s above 45 Hz) with [Thruster][thruster] by EZduzziteh (`space_ship_0.ogg`, 1–5 s above 850 Hz).
- Bed 2 uses [Thruster][thruster] by EZduzziteh, 1–5 s.
- Bed 3 combines [Thruster][thruster] by EZduzziteh, 1–4 s, with [Fireplace Sound Loop][fireplace] by PagDev (`fire.wav`, 1–4 s at 0.4× gain).


## Project audio masters

The project supplied the following mono 48 kHz Vorbis effects for use in YearEcho. No separate public license is asserted. Each numbered burst combines the matching WAV main and crackle at their original relative frame offset. The 90 ms ignite and chain_ignite clips use the mono WAV fold-down with 9 dB of gain before Vorbis encoding. Other entries come directly from the OGG master.

| File | SHA-256 | Source |
| --- | --- | --- |
| `ignite.ogg` | 9011ff920a77872f00ba5f83d25a4b95a03cb5f1c3a0a372a86683ecb90be39c | Project master |
| `burn.ogg` | b1da05c57b1990cbc8dfa115713690d0d814f4e9c72393f0dad28678c1ac8502 | Project master |
| `sparkler.ogg` | d6cd6ef367d95151b916eaeab2ccc1f90aed85c8666905c0dd59fd0f1ac9045b | Project master |
| `chain_ignite.ogg` | 42070b6bb388f797ca370304589b9a6b85ade695f6b6f115573a4f5326a2eaef | Project master |
| `chain_burn.ogg` | 1c0c6cb2ab4bed974f309b167a12a4bfa16f9e707804934ce603e7ce39c67990 | Project master |
| `firecracker/pop_1.ogg` | ea27f892f3744e2ccadeaff5b79390f2fdb5a8f7194c46d41cef1fbfc584d958 | Project master |
| `firecracker/pop_2.ogg` | 85780d543afd694178ff071d97b413336d48cd4749d69a4e8da152a079ae0328 | Project master |
| `firecracker/snap_1.ogg` | f633d45858be682eb0c052aac6dbf6e853794bcd5847062f2b4558571ca55007 | Project master |
| `firecracker/snap_2.ogg` | 3993844812d99246e9f5123dd9ec34bba97ec2b2f9e2eca77d70c16cd07f8fc2 | Project master |
| `firecracker/snap_3.ogg` | 0feda07c55f8b1514fec188bcfc58f3fe91cf391a5fa323ab5451f15d6fd157f | Project master |
| `firecracker/large_1.ogg` | bb5e944efe56b60a3ef5aa046e04fb64111115052f4c7834524dfab189f74a25 | Project master |
| `chain/hits/pop_001.ogg` | 9c76383e6395a9c4e130bd3143a35e9c5b45937ed300f72c6ccae34ecc57ea87 | Project master |
| `chain/hits/pop_002.ogg` | 13b42f0d3223bb5cd0b405f89b6aaf4ac9b1949109e466414dbecad5eb9cc2b5 | Project master |
| `chain/hits/pop_003.ogg` | 600e4a983d09d61721de4e0f610b608e0a9f5d44a2d8170b79923021385dc054 | Project master |
| `chain/hits/pop_004.ogg` | da4575ee20eb02bef06bc924daa0d78c8046b6c9c2943c72714ab9c180598b0a | Project master |
| `chain/hits/pop_005.ogg` | eabb3655817acdc9ed85b481b8ab0e09fa77e0775dad7269be5e354ab967219c | Project master |
| `chain/hits/pop_006.ogg` | 106f17589711fb5044acbda3c199f1e62ec96f5c4040ba9f21122dc0335380e1 | Project master |
| `chain/hits/pop_007.ogg` | ad2f1ba1b9d9e9d97da424c50d58271f4264a04f23722c824ae8457fe16ae68b | Project master |
| `chain/hits/pop_008.ogg` | 9bbd55eec832e4cba3c12f2197dce2b7d755b748ad5efbd5f30f3b04ca24e63c | Project master |
| `chain/hits/pop_009.ogg` | d4195957ca26d749df2251286468c7ded72382337f3cbd820057cf13746197a5 | Project master |
| `chain/hits/pop_010.ogg` | 3a0f52d4b7a155b1c3ca4eb0e98469da74241a6e7b5585396d198fba167025a4 | Project master |
| `chain/hits/pop_011.ogg` | 517b089f72dfa281028f05f029b4b76db85e7672542fb791fb86310764144f8a | Project master |
| `chain/hits/pop_012.ogg` | cc6520b37ff565d4d667d010733fc63fa2e5184db8bac0298d266d25336aa8b4 | Project master |
| `chain/hits/pop_013.ogg` | 721dc8678b1a1afccda038a07d09e0df6d49b2f80fe262997f4ee20f589443f3 | Project master |
| `chain/hits/pop_014.ogg` | e812a7633b26c447e02ec3fff92e4232c24621f7be715e7ca8f26373b65dd57b | Project master |
| `chain/hits/pop_015.ogg` | cc942caceb0280fd5b88d304f564fc8cf9c7da72577a56d4bf1bfafde945df39 | Project master |
| `chain/hits/pop_016.ogg` | 4fb24639bfdecd3942fe157d881d30449df1f4349791d0f7f32c6c637dd6f132 | Project master |
| `chain/hits/pop_017.ogg` | 03d7f5794a117b84d31991c82cd0d1e6b8b57da5cffdecf443a0b17345b61853 | Project master |
| `chain/hits/pop_018.ogg` | baeffd6fc80b58f6d233cff598fe19512afcb2ad40324492eb9976e6401bfd9f | Project master |
| `chain/hits/pop_019.ogg` | 91e3e1744663260b1ab9b40dcb1a1f598ca2699afe935b7533553a6b2642f62a | Project master |
| `chain/hits/pop_020.ogg` | 010276401d818b5fecd574c4a97e10a685f0995aa55d9dc180ff4adfecfe6385 | Project master |
| `chain/hits/pop_021.ogg` | 2b90e9d975fe3443bc55257baeef3d3f9d0f9930ae613cce9a4fb439167f8a5a | Project master |
| `chain/hits/pop_022.ogg` | dab07069e71c125d5448eb657b5d5482d492572482390b11b9f1a4b345dcd618 | Project master |
| `chain/hits/pop_023.ogg` | bf0bb410456cc61a855ffd8ecf59bf865eb89b6e3e242c6b43c0f645289f88fd | Project master |
| `chain/hits/pop_024.ogg` | 55b07223746aff66604c76e2df4d35887cf673506e6309bac5f44393c0e48d47 | Project master |
| `chain/hits/pop_025.ogg` | 65ab30166cfb53300e7084be123982aad56725fcc046bb4110242e2b379e269e | Project master |
| `chain/hits/pop_026.ogg` | eff206db3afe20b5b1555d37d16bd02ac9e3eceb75bfdb8f73d5813bc9cb9189 | Project master |
| `chain/hits/pop_027.ogg` | df7af5237acbe0fdffc559fd1607ef8910ed309ae54ec402da0394721353a9ab | Project master |
| `chain/hits/pop_028.ogg` | 9cfd5f2646630e80f6da39aafdeea43974c686762cd5a7915aff9b9f5c3c7bbe | Project master |
| `chain/hits/pop_029.ogg` | 21ab73d8dfbe2e2fba19441fd06d831677ceda1457f55b07878cf2b193d60192 | Project master |
| `chain/hits/pop_030.ogg` | 650ea749ec804b325437dc74aac47dd1c629a07d635532a99cf0db8aef66c648 | Project master |
| `chain/hits/pop_031.ogg` | ae4c0ff275f4ef91a9e7df1c8fb0abde730c1f157ae29c305ce3efa5e44e0fed | Project master |
| `chain/hits/pop_032.ogg` | cf38c14d2f5917393bf897d31d653876c9e5189d5b5a156f0c6eb7a185f17551 | Project master |
| `chain/hits/pop_033.ogg` | 8ac59b421716f5abdff703794efd788e1be1749d4d32f062a9cb1c91de41577f | Project master |
| `chain/hits/pop_034.ogg` | 86cc39de45c0c7567470fcbfa467e3c49ac0b416f27e92060e969961b1d15f9a | Project master |
| `chain/hits/pop_035.ogg` | 37185ec50e6201e09780adc6c6b311c2133004a9b9e1687dc06bf2ff97b8f058 | Project master |
| `chain/hits/pop_036.ogg` | a25a39fe0ccbd8d38e964bc0fd664551f426cb67fb6083fff10afcad19ec48d5 | Project master |
| `chain/hits/pop_037.ogg` | 47c1dc0f27eb73252c0f5626f42e8ee7e0c02a6dce45e1a6962e272d78d33735 | Project master |
| `chain/hits/pop_038.ogg` | de36255a660885da33cf640f61629a066934cebd703fa3105804ee0721175f74 | Project master |
| `chain/hits/pop_039.ogg` | 9795815c57127754fa4d417fdf20c555f365955480a99add78d7546afdf6cc57 | Project master |
| `chain/hits/pop_040.ogg` | 83531d5513fff4c41aa46f177b54870a5beead360ef5ec46ce1e2ef0bec008db | Project master |
| `chain/hits/pop_041.ogg` | af944c84d4d1c73961982af4cf6b546cdc03770271713caef1f8d3ca16748b14 | Project master |
| `chain/hits/pop_042.ogg` | a40a271c1ed46935b2cea0217a9a1d28b5ac87e620624efcd59d3912ad020441 | Project master |
| `chain/hits/pop_043.ogg` | 000504e2fc6baca5a7d1365080e475d4be7ae57abb5cd41cb4fbaaa786f3d99f | Project master |
| `chain/hits/pop_044.ogg` | 65c0daeec1a1a10d604185a2ee3a3515d3ad235ced1326917fc2cae79b8cb53c | Project master |
| `chain/hits/pop_045.ogg` | 8bc57fe8285724d781ccf26c57218dbf269e710a92e3f6322e9d15ef7d2042fd | Project master |
| `chain/hits/pop_046.ogg` | 1f0b561a5166ad4ae4a189efc5ab0281b672d09c4a3f03fce38beaee07677528 | Project master |
| `chain/hits/pop_047.ogg` | cd3bc2afebcaba83d8260aaf8f9490deb0b537288f445c5ada423484cb299a7c | Project master |
| `chain/hits/pop_048.ogg` | 7772f4857c07fc4421d23809ac50a0aea2e0484cb4c70037aa6f7639db5f22a0 | Project master |
| `chain/hits/pop_049.ogg` | dc8c0c92360bb91b3a07d1d7d70d19b6f9816b487efdbc77f70e0b8740a932d5 | Project master |
| `chain/hits/pop_050.ogg` | f9e7ea808e47315f980acb35630a736b34fc692f6c80f9b1a591e3902da5a91d | Project master |
| `chain/hits/pop_051.ogg` | 0027bae2e7ff32160fdcf18d908ab29e7c64734dbc112172444ad63362d9b6f0 | Project master |
| `chain/hits/pop_052.ogg` | 8cc609397004a0e4b97098ec23875452c05a6a96da5602370d8fb918301ce3c6 | Project master |
| `chain/hits/pop_053.ogg` | eb752bb6accb60b553da092d2a4179677d2d294b52fa0861385f7afc16933369 | Project master |
| `chain/hits/pop_054.ogg` | ac7858c74e9d9cf384c9a43ebc41b6b734f35d8a2a0225221c51f59422078b1c | Project master |
| `chain/hits/pop_055.ogg` | aa352ecfefb7d89d71fd45fa371dd64bb0e363aec233e73f552c6ae684839295 | Project master |
| `chain/hits/pop_056.ogg` | 11b5022710dc053f5c6b25defebbda322db56e058557a0e6c0130911a800e986 | Project master |
| `chain/hits/pop_057.ogg` | fc3ff10b4148a30dd1bfa3f176398108fb8d5fbe888089919985c31e115bd4ca | Project master |
| `chain/hits/pop_058.ogg` | d6738521ac0e88afac0932de33bba6f6af283ff32cc1dfea6b98c6852d8d1e99 | Project master |
| `chain/hits/pop_059.ogg` | 2130f4e486af80f96d272b928fd4df49b550a860f98b7c45693832e27ff563c5 | Project master |
| `chain/hits/pop_060.ogg` | 09fee8f8a3d8cda05f171593054170ca258430c643bd81c2e66e22d745975912 | Project master |
| `chain/hits/pop_061.ogg` | 49525e42d0cb121500d2123f126b1912592ba6f6ce73d8ee75132153a29fbb77 | Project master |
| `chain/hits/pop_062.ogg` | 62b643b7f2cc317e5569a4c284ce1527a14f9f66b29bae0abc597b1ce9ba9438 | Project master |
| `chain/hits/pop_063.ogg` | 04881d415758f6bd2af5957e0147e553e2d2b0e93a6df9b6ac3179ea1e2e1d90 | Project master |
| `chain/hits/pop_064.ogg` | 544622ebaf27807022c035e234dc0b058628b1322cccb95f6b759f690d1326cb | Project master |
| `chain/hits/pop_065.ogg` | 4fe3e1763fb81dcbe87735c495bd8f58cf17727cacb06d2c6f412311947c7240 | Project master |
| `chain/hits/pop_066.ogg` | a14e99e7d76cbb59c4849ee6a3bb9eff25726f168ef532cc24157953e7197a2a | Project master |
| `chain/hits/pop_067.ogg` | 1f40841169c469c555ebfbead832ccd915e70587f475dbbc8c7f729d8a5774b5 | Project master |
| `chain/hits/pop_068.ogg` | f72d49e959563cb12ce6dcc29e2219586a0e974d47046439d0a68639241dd189 | Project master |
| `chain/hits/pop_069.ogg` | c64e8bfe93bd8052870a39fbfd56fe0be3ba852f8f25638a672ea0c31b1f7798 | Project master |
| `chain/hits/pop_070.ogg` | fea758c8c13aad87e992d11dd5a3655a6ba1a9084f6aa1c02bc148629f20d3af | Project master |
| `chain/hits/pop_071.ogg` | 2cc871a69411e62858dcbf785f316667dc133f48d2710c430f54ddcc9246f12b | Project master |
| `chain/hits/pop_072.ogg` | 0097a60b735bd84c2fbe66bb4e2e6066a8d5c044ebf970952d358519ca8f8466 | Project master |
| `chain/hits/pop_073.ogg` | e88c007fd4b0117b1f1ea67bf030c12ce7e0e7ef804daf644e0b0a4ef77031dd | Project master |
| `chain/hits/pop_074.ogg` | 5838f781443d7565a307e57604a13b3db11f41273931634b7bb88d0a3abfc3ba | Project master |
| `chain/hits/pop_075.ogg` | 6cbf9a51b5763cb0d1cec54ab8d57b1bc5ec7294ac507227a2e81d74b73ecda7 | Project master |
| `chain/hits/pop_076.ogg` | 28750a152295d4576a303e73aefb2c4bfed81af7e3b5756073778059e53d925c | Project master |
| `chain/hits/pop_077.ogg` | f54f7d885e61294e25ec253dea1a2323e9c462689dc640bbdc980ebfbb91bba4 | Project master |
| `chain/hits/pop_078.ogg` | b19fe54ac4047fb4aed8344e06214f1660a686fca04ba292e7fcd93f531e66c6 | Project master |
| `chain/hits/pop_079.ogg` | 52f131822485d94976e7b2a33e3c7bc9695b574fe9b83bea530deb9788fea228 | Project master |
| `chain/hits/pop_080.ogg` | 508670074fa8d60b326af42d8075c85d989603e97aa03fb146ee66cea12a252c | Project master |
| `chain/hits/pop_081.ogg` | 4ed6fbcafe2106821a2df90fede8111bbab9c1d398b0bda416b6bd25d9c8d4cc | Project master |
| `chain/hits/pop_082.ogg` | 59c1e89b7186497bc9071d8602a0012b21e0b1c8081e4b1050eeb94784f29e49 | Project master |
| `chain/hits/pop_083.ogg` | 2ba4a734d445454c3e7acb1fd22422f5e4562b25302eb148398cde9cc8a89a6e | Project master |
| `chain/hits/pop_084.ogg` | 523ee3ebe08fa364a24a9bdd6ba9a50761f3755a2f150e644efea730cf5bd662 | Project master |
| `chain/hits/pop_085.ogg` | 393fbdd94d96744e178ed7a42731ad0b66f308461a5640848c4156147e152580 | Project master |
| `chain/hits/pop_086.ogg` | 16bc85629b59df673bca6ba7802ab9fb15b79ad2bf3469ff380c558de987a2fd | Project master |
| `chain/hits/pop_087.ogg` | 12923445c292b0723e6c109effa5e9488cbbb8b90f3078fae4bb00a62b123e7c | Project master |
| `chain/hits/pop_088.ogg` | 370b5c7539e2e5a89d9c6311154a8546129c09fc8b4b74905b73db7859e28aa7 | Project master |
| `chain/hits/pop_089.ogg` | a3c4ec3cc7c53f95842a4ea6e7f47c753f4ecdd8d8479a606267fb5e388709e0 | Project master |
| `chain/hits/pop_090.ogg` | ade8b65cad1826ae0ad496152459c6ea8071571590653dda72a5229d2f8e4534 | Project master |
| `chain/hits/pop_091.ogg` | 2eb8dba905fcd5e8de409989c540a287235269e48180ba5af80e7929f1a9a3a4 | Project master |
| `chain/hits/pop_092.ogg` | ede6af860aea5c161b187cd72affcd53c0b83c56175c33c89ee4c4f04aaaf5a9 | Project master |
| `chain/hits/pop_093.ogg` | ddef15f62f8d0682b1526cb0a7a278acc5a4258611ccdf533238de1a23a3cc5d | Project master |
| `chain/hits/pop_094.ogg` | 2bc90bde0b7250316248dde181fc4e7d3cdf933c3fd808e4d95e5646eb318e48 | Project master |
| `chain/hits/pop_095.ogg` | 5afd190f2dcab1f44331c0a593ee6a8d649c4eddff7c1a1258d4312502595405 | Project master |
| `chain/hits/pop_096.ogg` | 1bc49d5eb4693837c539d0033f6619913fc166b49bd06c7647b301ffbe963534 | Project master |
| `chain/hits/pop_097.ogg` | cdbf8325ded3460b23a37884b453658ff35f84c9d113222c513ccb6c1424e346 | Project master |
| `chain/hits/pop_098.ogg` | 7493e9a22d7961eea06cafab0624b75bf574eeca5c6242e0c4399ba43c09f491 | Project master |
| `chain/hits/pop_099.ogg` | 002a2544334ce0b25a1d41a202d6c96a438c5b0945f2731905a1be2baac51501 | Project master |
| `chain/hits/pop_100.ogg` | fa997e89d0ed08b1f4366718a28bcd19f65e50bc6584f8c9978f17758c68e2c9 | Project master |
| `chain/hits/pop_101.ogg` | 9528e1802b035c01270585be82fa24a0a0487da369994c7c303d2089b16bd2a1 | Project master |
| `chain/hits/pop_102.ogg` | 211dbea899f3d2dd5ff03237d06b0c2f01970fad81dc26093ac480903610ab69 | Project master |
| `chain/hits/pop_103.ogg` | 4c8bc7511fc9c82801b75d8fa1a34616e4f65c1cdca4c24decdb8619bdde0f6d | Project master |
| `chain/hits/pop_104.ogg` | a29a2fa0cfc1caf3404836dcc2191f638d1af3f7d5b80be72449a67ccb67ea6f | Project master |
| `chain/hits/pop_105.ogg` | 003e36e41722c8003eb3c6c35632e99dfadffe27b883a86618c38d94d38000dc | Project master |
| `chain/hits/pop_106.ogg` | a66e14117fb67f41530295d149e2304134a1958d79027b63809c0eba1598b4ea | Project master |
| `chain/hits/pop_107.ogg` | 65d204003e0c253358730ec0f50a53a544461639d2e09e8aea64fd3e4ced7236 | Project master |
| `chain/hits/pop_108.ogg` | 6256638d65e0baa6f1859ce931419f175c12045761ca4aaff7f0a81c4c8c146f | Project master |
| `chain/hits/pop_109.ogg` | 7e090eebd0a46f94be87dd9db2a1e67150e041b405c32ce6dc67d763c3893045 | Project master |
| `chain/hits/pop_110.ogg` | f6f1c27572c84393f2f31ce30a346d7a793ef7c8e02d5a4056d21c9ded317c3f | Project master |
| `chain/hits/pop_111.ogg` | f6221fed1c3e032ff109140c062e477a73acd0b58ec50deac08e1402287bc33c | Project master |
| `firework/tube/fuse_01.ogg` | 472e8ce70edf6829d6a4306a2640abf0c2ce139b1d491a5b3c10d5b0a1f1cef9 | Project master |
| `firework/tube/flight_01.ogg` | 2bba54164b1a64e10a6cb412b3451a5243d5e643b190092004e244e811e81dec | Project master |
| `firework/tube/burst_01.ogg` | bf5c747b27eb580ecfd039b0eed33ef90df46e270afdee8c3c72cba8c9066730 | Project master |
| `firework/tube/flight_02.ogg` | ee56da259d627c87eeb3bb3d8b10b3197d5e5cd7a6585151334f1f3c02c274fc | Project master |
| `firework/tube/burst_02.ogg` | 14f67300773c2efad16731cb66cedfe059bb5c97858979beda53f89b6d0851a7 | Project master |
| `firework/tube/flight_03.ogg` | 95a3bffe4c1f6b3a1aa3b893b00a8fdf7750db5480a54e2b1f8bec698c4b5de2 | Project master |
| `firework/tube/burst_03.ogg` | f42ff22949fadae55b50ed7f2f7aea9bdc1a9342f20d8c94e0394719597e8cba | Project master |
| `firework/tube/flight_04.ogg` | e80d3f2efa4994def9ff7befc86cbf515dc9ae0b7a221958305169a4afc90cc2 | Project master |
| `firework/tube/burst_04.ogg` | 7165c15e54ead018c1d031822e653e0e6f05aa446f75e6a52969eb46c5da4883 | Project master |
| `firework/large/fuse_01.ogg` | 6d27cb91d85f8718057514c9bf7d51da4d3298479339f2c5926b837acda657d0 | Project master |
| `firework/large/flight_01.ogg` | 42d70f08e455838845d426b09bc11a2a76205c6b53ce600e8a3fbd52dbd8bf43 | Project master |
| `firework/large/burst_01.ogg` | 22e673d693798e672fd54d1e31b42f7269391a07ccfedc1e5b69bec6537d6ca2 | Project master |
| `firework/large/flight_02.ogg` | 3b3956e508ee548224f5aad6cf3997d0abc0cfcb3bdab56040d44a11d77b4362 | Project master |
| `firework/large/burst_02.ogg` | 80afed420d7f071908a3cd9793f71905c93e5c87cf75864fde7cbb93d30ea115 | Project master |
| `firework/large/flight_03.ogg` | 9239a7db5cdcca899a16e260e69ec6828614d30d44258d0075afdbae28315fec | Project master |
| `firework/large/burst_03.ogg` | e3a383b76054dc52d1d954384d4c5e4cbda66641a86fda9702039c88b923049b | Project master |
| `firework/large/flight_04.ogg` | b49361cbf6f7ce723ab53954af5d1b68cbdfe584452de5b2f99c20bbac8d53a0 | Project master |
| `firework/large/burst_04.ogg` | 3227743e5e1dba1a9c3d843ddbec28aa684f7a9c210518a687350c344ab1ef67 | Project master |
| `firework/large/flight_05.ogg` | e26092d8963b87cff707941801564ea7f230491366d4c5a950fc8fae7c00a5c9 | Project master |
| `firework/large/burst_05.ogg` | 4a04b0d8faeba9d9800cd7c1ed08518686cc0a109ea52148fa73ad05d415fb70 | Project master |
| `firework/large/flight_06.ogg` | 06abaab40182059e00c20be16b810c6c5c50323a76c06a5cf898c356d6f32792 | Project master |
| `firework/large/burst_06.ogg` | 77cd9aa82c757417c1d211b08bc6289c46401fd2c30671ecb00a4b2702fdcfed | Project master |
| `firework/large/flight_07.ogg` | 64560be4ea25e09413ac1f1174116a4592ce2871469ab2c53c9f7c791a33a79a | Project master |
| `firework/large/burst_07.ogg` | 97fc58c5db1d994f2a7ce4f3092da2d645e17a8ad1a5dde7b739a8abcf50cdc7 | Project master |
| `firework/large/flight_08.ogg` | 2984a2a2269461cb759f9a72a7884c3d571969d4f37381ad69cc67af7d3ed2c1 | Project master |
| `firework/large/burst_08.ogg` | 408825c129ba72dd945e79e1f95b700cdff41b41e1962e023bb42daf46bd598c | Project master |
| `firework/long/fuse_01.ogg` | a93a1e4845dd28b0f5ef3256e91fb9f2a703a3d83cde853a8c8c8e7ca390600a | Project master |
| `firework/long/flight_01.ogg` | fdc73a7632ca111bb24b41193f98286b1ef6d0196834bff408634b6cf3fc26f1 | Project master |
| `firework/long/burst_01.ogg` | d13bb6ee0239536020992d6f300e7509fe5d2e867531305badf1b1544b24afb1 | Project master |
| `firework/long/flight_02.ogg` | 435c33f9c77d5d2f0bc911651498ebcdd8f852ac8e74f981ace9ae46fa63dc24 | Project master |
| `firework/long/burst_02.ogg` | 4d3a88e1a585cc6c5980340fe14f51b6cd8547c8451d12432550dfb57f4b9a2f | Project master |
| `firework/long/flight_03.ogg` | 9534361ee98c0ba12a7992212490e8f21594c549e828ef0249cca97e87bd8679 | Project master |
| `firework/long/burst_03.ogg` | 1627f6a11b690f60a582a4bcde1518f0c35e632d413f5b16f1b0b93f1783e0fb | Project master |
| `firework/long/flight_04.ogg` | 0b90af27acedbb3d573537088a0df960daeae1e8c4b0f0889e0d9d3999055c35 | Project master |
| `firework/long/burst_04.ogg` | f722b37183f0232a6cc66fe319776cc5e134484ded9d32466cc611cf0dd5ec45 | Project master |
| `firework/long/flight_05.ogg` | 95c12a3898d5c7916c372cd2fc0365d3f6a7b1c47ba43657c60aa47a2c82a48f | Project master |
| `firework/long/burst_05.ogg` | a92e2a7ef615ee3ba4414cd8d3c512fdeac6c8c04f79210123db305e8604f4ec | Project master |
| `firework/long/flight_06.ogg` | f961d928d187340d7d961f5374d63768dba5ce951b29a0a9a52e79d5ce53e4cf | Project master |
| `firework/long/burst_06.ogg` | d2d492ef18edcbbeda4c88c924212a4d38f5122d7839ba8b1c2cb6b37235b711 | Project master |
| `firework/rocket/fuse_01.ogg` | aab3428957631c590771c3d3ad695b7f569289f0a3f8a7d1c966c064d45abfe4 | Project master |
| `firework/rocket/flight_01.ogg` | b554b2f3a7d6f63e89a374e8642fd831c2f9d394bcd889af6befa1b5c5ad26fa | Project master |
| `firework/rocket/burst_01.ogg` | 03c3345af79ff28378071105821c8c24c791ee8ebb519e003349c4655f756c87 | Project master |

[tnt]: https://github.com/luanti-org/minetest_game/blob/9e895af6e9feb98332fa1a778001442f5669bc20/mods/tnt/README.md
[fuse]: https://opengameart.org/content/simple-fuse-sound
[crackle]: https://opengameart.org/content/fire-crackling
[engine]: https://opengameart.org/content/rocket-engine
[thruster]: https://opengameart.org/content/thruster
[fireplace]: https://opengameart.org/content/fireplace-sound-loop

## Instrument samples

See `GUZHENG-CREDITS.txt` and `INSTRUMENT-CREDITS.txt` in the JAR for authors, source links, licenses and edits. The percussion entries list the original recordings and the SoundFont adaptation respectively.

| Path | Source | License |
| --- | --- | --- |
| `guzheng/a2.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/a3.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/a4.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/b2.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/b3.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/b4.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/c2.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/c3.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/c4.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/d2.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/d3.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/d4.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/e2.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/e3.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/e4.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/f2.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/f3.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/f4.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/g2.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/g3.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `guzheng/g4.ogg` | Pufermufin / XSXB-Band-Samples | CC0 1.0 |
| `erhu_stac/a3.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/a4.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/a5.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/b3.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/b4.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/b5.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/c3.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/c4.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/c5.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/d3.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/d4.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/d5.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/e3.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/e4.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/e5.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/f3.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/f4.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/f5.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/g3.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/g4.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_stac/g5.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/a3.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/a4.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/a5.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/b3.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/b4.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/b5.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/c3.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/c4.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/c5.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/d3.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/d4.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/d5.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/e3.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/e4.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/e5.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/f3.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/f4.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/f5.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/g3.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/g4.ogg` | Aliexpress Erhu | CC0 1.0 |
| `erhu_sus/g5.ogg` | Aliexpress Erhu | CC0 1.0 |
| `suona/a4.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/a5.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/a6.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/b4.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/b5.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/b6.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/c4.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/c5.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/c6.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/d4.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/d5.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/d6.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/e4.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/e5.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/e6.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/f4.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/f5.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/f6.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/g4.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/g5.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `suona/g6.ogg` | VSCO 2 CE oboe | CC0 1.0 |
| `dizi/a4.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/a5.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/a6.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/b4.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/b5.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/b6.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/c4.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/c5.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/c6.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/d4.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/d5.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/d6.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/e4.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/e5.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/e6.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/f4.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/f5.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/f6.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/g4.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/g5.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi/g6.ogg` | Dizi-SUTD-Membrane-v2 | CC BY 4.0 |
| `dizi_fast/a4.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/a5.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/a6.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/b4.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/b5.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/b6.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/c4.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/c5.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/c6.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/d4.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/d5.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/d6.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/e4.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/e5.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/e6.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/f4.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/f5.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/f6.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/g4.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/g5.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `dizi_fast/g6.ogg` | Dizi-SUTD-Membrane-v2, trimmed attack | CC BY 4.0 |
| `daluo/daluo_44.ogg` | Beijing Opera Percussion / Jingju-Percussion-CCBY3-v2 | CC BY 4.0 / CC BY 3.0 |
| `daluo/daluo_45.ogg` | Beijing Opera Percussion / Jingju-Percussion-CCBY3-v2 | CC BY 4.0 / CC BY 3.0 |
| `naobo/naobo_24.ogg` | Beijing Opera Percussion / Jingju-Percussion-CCBY3-v2 | CC BY 4.0 / CC BY 3.0 |
| `naobo/naobo_57.ogg` | Beijing Opera Percussion / Jingju-Percussion-CCBY3-v2 | CC BY 4.0 / CC BY 3.0 |
| `xiaoluo/xiaoluo_26.ogg` | Beijing Opera Percussion / Jingju-Percussion-CCBY3-v2 | CC BY 4.0 / CC BY 3.0 |
| `xiaoluo/xiaoluo_62.ogg` | Beijing Opera Percussion / Jingju-Percussion-CCBY3-v2 | CC BY 4.0 / CC BY 3.0 |
