package com.ramagro.ai.data.seed

import com.ramagro.ai.data.model.RegionPreset

/**
 * Public Indian settlement centres, offline extract from GeoNames cities5000 (CC BY 4.0).
 * Generation: 2026-12-29 UTC; source URL, input digests, transformations and limitations:
 * docs/farm-tools/public-data.md. No user coordinates are ever stored here.
 * Blocks are deliberately limited in size to avoid JVM string constant limits.
 */
internal object FarmPublicTownData {
    private val blocks = arrayOf(
        """1277476	Bamboo Flat	Bamboo Flat	Andaman and Nicobar	Andaman and Nicobar	Andaman and Nicobar	Andaman and Nicobar	11.7000	92.7167	7962
12524333	Campbell Bay	Campbell Bay	Nicobar	Nicobar	Andaman and Nicobar	Andaman and Nicobar	7.0083	93.8942	5736
1272607	Diglipur	दिगलीपुर	North  & Middle Andaman	North  & Middle Andaman	Andaman and Nicobar	Andaman and Nicobar	13.2667	93.0000	42877
13156742	Garacharma	Garacharma	South Andaman	South Andaman	Andaman and Nicobar	Andaman and Nicobar	11.6137	92.7036	14419
1263259	Mayabandar	Mayabandar	North  & Middle Andaman	North  & Middle Andaman	Andaman and Nicobar	Andaman and Nicobar	12.9095	92.9035	23912
1259385	Port Blair	पोर्ट ब्लेयर	South Andaman	South Andaman	Andaman and Nicobar	Andaman and Nicobar	11.6661	92.7464	112050
13156741	Prothrapur	Prothrapur	South Andaman	South Andaman	Andaman and Nicobar	Andaman and Nicobar	11.6180	92.7244	10308
11184472	Rangat	Rangat	North  & Middle Andaman	North  & Middle Andaman	Andaman and Nicobar	Andaman and Nicobar	12.5060	92.9155	38824
1279356	Addanki	Addanki	Bapatla	Bapatla	Andhra Pradesh	Andhra Pradesh	15.8106	79.9734	28547
1279335	Adoni	Adoni	Kurnool	Kurnool	Andhra Pradesh	Andhra Pradesh	15.6279	77.2750	184625
1279123	Akividu	Akividu	West Godavari	West Godavari	Andhra Pradesh	Andhra Pradesh	16.5822	81.3811	40413
7302805	Akkarampalle	Akkarampalle	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.6500	79.4200	44219
1278935	Amalapuram	Amalapuram	Konaseema	Konaseema	Andhra Pradesh	Andhra Pradesh	16.5787	82.0061	53231
12261477	Amaravati	Amaravati	Guntur	Guntur	Andhra Pradesh	Andhra Pradesh	16.5140	80.5160	103000
12465603	Amaravati	Amaravati	Guntur	Guntur	Andhra Pradesh	Andhra Pradesh	16.5417	80.5153	0
1278698	Amudalavalasa	Amudalavalasa	Srikakulam	Srikakulam	Andhra Pradesh	Andhra Pradesh	18.4103	83.9030	39799
1278688	Anakapalle	Anakapalle	Anakapalli	Anakapalli	Andhra Pradesh	Andhra Pradesh	17.6913	83.0040	86519
1278672	Anantapur	अनंतपूर	Anantapur	Anantapur	Andhra Pradesh	Andhra Pradesh	14.6778	77.6081	267161
13156746	Arempudi	Arempudi	Kakinada	Kakinada	Andhra Pradesh	Andhra Pradesh	17.2696	82.3751	5073
1278201	Atmakur	Atmakur	Nandyal	Nandyal	Andhra Pradesh	Andhra Pradesh	15.8811	78.5870	35137
1278178	Attili	Attili	West Godavari	West Godavari	Andhra Pradesh	Andhra Pradesh	16.7000	81.6000	68196
1278122	Avanigadda	Avanigadda	Krishna	Krishna	Andhra Pradesh	Andhra Pradesh	16.0215	80.9181	25761
13156773	Avilala	Avilala	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.6111	79.4208	24839
10768113	Badampudi	Badampudi	Eluru	Eluru	Andhra Pradesh	Andhra Pradesh	16.8259	81.4740	6654
1277949	Badvel	Badvel	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.7451	79.0629	70626
10787928	Balaga	Balaga	Srikakulam	Srikakulam	Andhra Pradesh	Andhra Pradesh	18.3154	83.8933	9071
13156760	Bandarulanka	Bandarulanka	Konaseema	Konaseema	Andhra Pradesh	Andhra Pradesh	16.5828	81.9617	11470
1277330	Banganapalle	Banganapalle	Nandyal	Nandyal	Andhra Pradesh	Andhra Pradesh	15.3177	78.2267	25325
1277183	Bapatla	Bapatla	Bapatla	Bapatla	Andhra Pradesh	Andhra Pradesh	15.9042	80.4674	70777
1276416	Betamcherla	Betamcherla	Nandyal	Nandyal	Andhra Pradesh	Andhra Pradesh	15.4514	78.1480	38994
11268912	Bhanumukkala	Bhanumukkala	Nandyal	Nandyal	Andhra Pradesh	Andhra Pradesh	15.3119	78.2277	14307
1276054	Bhattiprolu	Bhattiprolu	Bapatla	Bapatla	Andhra Pradesh	Andhra Pradesh	16.1026	80.7807	18001
1275947	Bhimavaram	Bhimavaram	West Godavari	West Godavari	Andhra Pradesh	Andhra Pradesh	16.5408	81.5232	146961
1275930	Bhimunipatnam	Bhimunipatnam	Visakhapatnam	Visakhapatnam	Andhra Pradesh	Andhra Pradesh	17.8902	83.4520	55082
11419015	Bhuja Bhuja Nellore	Bhuja Bhuja Nellore	Nellore	Nellore	Andhra Pradesh	Andhra Pradesh	14.3947	79.9399	10927
1275406	Bobbili	बोब्बिलि	Vizianagaram District	Vizianagaram District	Andhra Pradesh	Andhra Pradesh	18.5737	83.3593	56819
13156745	Bowluvada	Bowluvada	Anakapalli	Anakapalli	Andhra Pradesh	Andhra Pradesh	17.7455	82.9886	5001
1274861	Challapalle	Challapalle	Krishna	Krishna	Andhra Pradesh	Andhra Pradesh	16.1176	80.9314	16841
10768055	Chebrolu	Chebrolu	Eluru	Eluru	Andhra Pradesh	Andhra Pradesh	16.8223	81.3973	14216
7302808	Chemmumiahpet	Chemmumiahpet	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.4629	78.8119	31416
13156754	Chennamukkapalle	Chennamukkapalle	Annamayya	Annamayya	Andhra Pradesh	Andhra Pradesh	14.0595	78.7698	7065
11184819	Cherlopalle	Cherlopalle	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.6137	79.3652	6143
13156751	Chidiga	Chidiga	Kakinada	Kakinada	Andhra Pradesh	Andhra Pradesh	16.9629	82.2124	6365
1274213	Chilakalurupet	Chilakalurupet	Palnadu	Palnadu	Andhra Pradesh	Andhra Pradesh	16.0899	80.1671	101398
7302830	Chinnachowk	चिन्नाचौक	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.4752	78.8354	64053
10784527	Chintalavalasa	Chintalavalasa	Vizianagaram District	Vizianagaram District	Andhra Pradesh	Andhra Pradesh	18.0670	83.4091	5921
1274127	Chintapalle	Chintapalle	Alluri Sitharama Raju	Alluri Sitharama Raju	Andhra Pradesh	Andhra Pradesh	17.8712	82.3511	7888
1274116	Chipurupalle	Chipurupalle	Vizianagaram District	Vizianagaram District	Andhra Pradesh	Andhra Pradesh	18.3114	83.5685	25898
1274106	Chirala	Chirala	Bapatla	Bapatla	Andhra Pradesh	Andhra Pradesh	15.8239	80.3522	92942
1274033	Chittoor	चितूर	Chittoor	Chittoor	Andhra Pradesh	Andhra Pradesh	13.2105	79.0956	160722
1274020	Chodavaram	Chodavaram	Anakapalli	Anakapalli	Andhra Pradesh	Andhra Pradesh	17.8288	82.9353	29000
1273795	Cumbum	Cumbum	Prakasam	Prakasam	Andhra Pradesh	Andhra Pradesh	15.5817	79.1106	22653
1273448	Darsi	Darsi	Prakasam	Prakasam	Andhra Pradesh	Andhra Pradesh	15.7698	79.6794	33418
1272842	Dharmavaram	Dharmavaram	Sri Sathya Sai	Sri Sathya Sai	Andhra Pradesh	Andhra Pradesh	14.4144	77.7203	121874
1272722	Dhone	Dhone	Nandyal	Nandyal	Andhra Pradesh	Andhra Pradesh	15.3952	77.8715	59272
1272587	Diguvametta	Diguvametta	Prakasam	Prakasam	Andhra Pradesh	Andhra Pradesh	15.3951	78.8293	5166
11269054	Dommaranandyala	Dommaranandyala	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.8641	78.3641	8337
13156776	Dowleswaram	Dowleswaram	East Godavari	East Godavari	Andhra Pradesh	Andhra Pradesh	16.9476	81.7799	44637
10767998	Dwaraka Tirumala	Dwaraka Tirumala	Eluru	Eluru	Andhra Pradesh	Andhra Pradesh	16.9543	81.2558	5543
1272084	Elamanchili	Elamanchili	Anakapalli	Anakapalli	Andhra Pradesh	Andhra Pradesh	17.5491	82.8575	27265
1272051	Eluru	एलुरु	Eluru	Eluru	Andhra Pradesh	Andhra Pradesh	16.7131	81.1044	218020
1272045	Emmiganur	Emmiganur	Kurnool	Kurnool	Andhra Pradesh	Andhra Pradesh	15.7720	77.4835	95149
1272008	Erraguntla	Erraguntla	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.6385	78.5397	32574
1271985	Etikoppaka	Etikoppaka	Anakapalli	Anakapalli	Andhra Pradesh	Andhra Pradesh	17.5000	82.7333	12000
1271791	Gajapatinagaram	Gajapatinagaram	Vizianagaram District	Vizianagaram District	Andhra Pradesh	Andhra Pradesh	18.2794	83.3365	5687
7302833	Gajuwaka	गजुवका	Visakhapatnam	Visakhapatnam	Andhra Pradesh	Andhra Pradesh	17.7000	83.2167	258944
1271613	Gannavaram	Gannavaram	Krishna	Krishna	Andhra Pradesh	Andhra Pradesh	16.5409	80.8021	19410
13156756	Gavaravaram	Gavaravaram	Eluru	Eluru	Andhra Pradesh	Andhra Pradesh	16.7163	81.0831	10029
1271213	Giddalur	Giddalur	Prakasam	Prakasam	Andhra Pradesh	Andhra Pradesh	15.3744	78.9261	35150
1271062	Gokavaram	Gokavaram	East Godavari	East Godavari	Andhra Pradesh	Andhra Pradesh	17.2582	81.8499	16389
1270974	Gooty	गूटी	Anantapur	Anantapur	Andhra Pradesh	Andhra Pradesh	15.1184	77.6378	48658
11271185	Gopavaram	Gopavaram	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.7841	78.5729	22936
1270923	Gorantla	Gorantla	Sri Sathya Sai	Sri Sathya Sai	Andhra Pradesh	Andhra Pradesh	13.9841	77.7722	24586
1270801	Gudivada	Gudivada	Krishna	Krishna	Andhra Pradesh	Andhra Pradesh	16.4355	80.9955	118167
1270798	Gudlavalleru	Gudlavalleru	Krishna	Krishna	Andhra Pradesh	Andhra Pradesh	16.3500	81.0500	10902
1270791	Gudur	Gudur	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	14.1509	79.8521	74851
1270670	Guntakal	गंतलक	Anantapur	Anantapur	Andhra Pradesh	Andhra Pradesh	15.1711	77.3624	126270
10778128	Guntupalle	Guntupalle	NTR	NTR	Andhra Pradesh	Andhra Pradesh	16.5679	80.5476	11187
1270668	Guntur	गुंटुर	Guntur	Guntur	Andhra Pradesh	Andhra Pradesh	16.2997	80.4573	670073
1270079	Hindupur	Hindupur	Sri Sathya Sai	Sri Sathya Sai	Andhra Pradesh	Andhra Pradesh	13.8281	77.4914	151677
1270057	Hiramandalam	Hiramandalam	Srikakulam	Srikakulam	Andhra Pradesh	Andhra Pradesh	18.6709	83.9505	6603
13156764	Hukumpeta	Hukumpeta	East Godavari	East Godavari	Andhra Pradesh	Andhra Pradesh	16.9887	81.8017	16985
10778122	Ibrahimpatnam	Ibrahimpatnam	NTR	NTR	Andhra Pradesh	Andhra Pradesh	16.5830	80.5143	29432
1269827	Ichchapuram	Ichchapuram	Srikakulam	Srikakulam	Andhra Pradesh	Andhra Pradesh	19.1139	84.6872	36493
13156777	Jaggaiahpet	Jaggaiahpet	NTR	NTR	Andhra Pradesh	Andhra Pradesh	16.8915	80.0955	53530
1269570	Jaggayyapeta	Jaggayyapeta	NTR	NTR	Andhra Pradesh	Andhra Pradesh	16.8938	80.0981	41180
1269323	Jammalamadugu	Jammalamadugu	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.8468	78.3831	46069
13156747	Jarjapupeta	Jarjapupeta	Vizianagaram District	Vizianagaram District	Andhra Pradesh	Andhra Pradesh	18.1807	83.4403	5761
1273800	Kadapa	Kadapa	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.4800	78.8235	344893
1268673	Kadiri	Kadiri	Sri Sathya Sai	Sri Sathya Sai	Andhra Pradesh	Andhra Pradesh	14.1117	78.1598	89429
1268627	Kaikalur	Kaikalur	Eluru	Eluru	Andhra Pradesh	Andhra Pradesh	16.5515	81.2140	20763
1268626	Kaikaram	Kaikaram	Eluru	Eluru	Andhra Pradesh	Andhra Pradesh	16.8108	81.3661	9532
1268561	Kakinada	Kakinada	Kakinada	Kakinada	Andhra Pradesh	Andhra Pradesh	16.9604	82.2381	384182
10849508	Kakkalapalle	Kakkalapalle	Anantapur	Anantapur	Andhra Pradesh	Andhra Pradesh	14.6415	77.5668	30128
7302838	Kalyandurg	Kalyandurg	Anantapur	Anantapur	Andhra Pradesh	Andhra Pradesh	14.5452	77.1055	32328
1268277	Kamalapuram	Kamalapuram	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.5983	78.6695	14677
13156748	Kanapaka	Kanapaka	Vizianagaram District	Vizianagaram District	Andhra Pradesh	Andhra Pradesh	18.1146	83.3743	5960
1268111	Kandukur	Kandukur	Nellore	Nellore	Andhra Pradesh	Andhra Pradesh	15.2154	79.9039	57246
1268059	Kanigiri	Kanigiri	Prakasam	Prakasam	Andhra Pradesh	Andhra Pradesh	15.4055	79.5069	25045
13156774	Kanigiri U	Kanigiri U	Prakasam	Prakasam	Andhra Pradesh	Andhra Pradesh	15.4064	79.5070	37420
1268024	Kankipadu	Kankipadu	Krishna	Krishna	Andhra Pradesh	Andhra Pradesh	16.4353	80.7672	14616
13156752	Kantabamsuguda	Kantabamsuguda	Alluri Sitharama Raju	Alluri Sitharama Raju	Andhra Pradesh	Andhra Pradesh	18.3226	82.8826	6714
7302825	Kanuru	कनुरु	Krishna	Krishna	Andhra Pradesh	Andhra Pradesh	16.2858	81.2546	43696
10778953	Kanuru	Kanuru	Krishna	Krishna	Andhra Pradesh	Andhra Pradesh	16.4985	80.6914	49006
1267573	Kasibugga	Kasibugga	Srikakulam	Srikakulam	Andhra Pradesh	Andhra Pradesh	18.7593	84.4161	57507
7302834	Katheru	Katheru	East Godavari	East Godavari	Andhra Pradesh	Andhra Pradesh	17.0379	81.7760	23572
1267394	Kavali	Kavali	Nellore	Nellore	Andhra Pradesh	Andhra Pradesh	14.9163	79.9945	90099
1266209	Kondapalle	Kondapalle	NTR	NTR	Andhra Pradesh	Andhra Pradesh	16.6199	80.5424	38714
1266094	Korukollu	Korukollu	Eluru	Eluru	Andhra Pradesh	Andhra Pradesh	16.5000	81.2500	8543
1266070	Kosigi	Kosigi	Kurnool	Kurnool	Andhra Pradesh	Andhra Pradesh	15.8551	77.2446	15455
1265913	Kottavalasa	Kottavalasa	Vizianagaram District	Vizianagaram District	Andhra Pradesh	Andhra Pradesh	17.8904	83.1907	14321
1265888	Kovur	Kovur	Nellore	Nellore	Andhra Pradesh	Andhra Pradesh	14.5005	79.9852	35600
1265886	Kovvur	Kovvur	East Godavari	East Godavari	Andhra Pradesh	Andhra Pradesh	17.0162	81.7293	40379
1265555	Kuppam	Kuppam	Chittoor	Chittoor	Andhra Pradesh	Andhra Pradesh	12.7493	78.3419	21963
1265491	Kurnool	कर्नूल	Kurnool	Kurnool	Andhra Pradesh	Andhra Pradesh	15.8289	78.0360	460184
13156769	L.A.Sagaram	L.A.Sagaram	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.9034	79.8906	19904
1264647	Macherla	Macherla	Palnadu	Palnadu	Andhra Pradesh	Andhra Pradesh	16.4764	79.4353	57290
1264637	Machilipatnam	Machilipatnam	Krishna	Krishna	Andhra Pradesh	Andhra Pradesh	16.1875	81.1389	192827
1264621	Madanapalle	मदनपल्ली	Annamayya	Annamayya	Andhra Pradesh	Andhra Pradesh	13.5503	78.5029	180180
1264525	Madugula	Madugula	Anakapalli	Anakapalli	Andhra Pradesh	Andhra Pradesh	17.9159	82.8158	14741
10784526	Malicherla	Malicherla	Vizianagaram District	Vizianagaram District	Andhra Pradesh	Andhra Pradesh	18.0710	83.4002	5229
11253678	Mamidalapadu	Mamidalapadu	Kurnool	Kurnool	Andhra Pradesh	Andhra Pradesh	15.8541	78.0148	26694
1263898	Mandapeta	Mandapeta	Konaseema	Konaseema	Andhra Pradesh	Andhra Pradesh	16.8625	81.9292	56063
1263888	Mandasa	Mandasa	Srikakulam	Srikakulam	Andhra Pradesh	Andhra Pradesh	18.8683	84.4630	9287
1263797	Mangalagiri	मंगलगिरी	Guntur	Guntur	Andhra Pradesh	Andhra Pradesh	16.4308	80.5682	107197
13156767	Mangalam	Mangalam	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.6575	79.4626	19318
11416577	Mangampeta	Mangampeta	Annamayya	Annamayya	Andhra Pradesh	Andhra Pradesh	14.0158	79.3137	5175
11420598	Mangasamudram	Mangasamudram	Chittoor	Chittoor	Andhra Pradesh	Andhra Pradesh	13.2291	79.0909	8113
1263504	Markapur	Markapur	Prakasam	Prakasam	Andhra Pradesh	Andhra Pradesh	15.7353	79.2685	71092
13156759	Modameedipalle	Modameedipalle	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.7360	78.5606	11397
11269055	Moragudi	Moragudi	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.8626	78.3788	6812
13156763	Morampudi	Morampudi	East Godavari	East Godavari	Andhra Pradesh	Andhra Pradesh	16.9800	81.8371	15346
1262671	Muddanuru	Muddanuru	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.6872	78.3931	9775
10789082	Mulaguntapadu	Mulaguntapadu	Prakasam	Prakasam	Andhra Pradesh	Andhra Pradesh	15.2640	80.0196	7145
13156753	Murakambattu	Murakambattu	Chittoor	Chittoor	Andhra Pradesh	Andhra Pradesh	13.2463	79.1187	6812
13156765	Nadim Tiruvuru	Nadim Tiruvuru	NTR	NTR	Andhra Pradesh	Andhra Pradesh	17.1121	80.6088	18567
1262270	Nagalapuram	Nagalapuram	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.3884	79.7962	34026
1262240	Nagari	Nagari	Chittoor	Chittoor	Andhra Pradesh	Andhra Pradesh	13.3214	79.5856	62253
1262196	Nagireddipalli	Nagireddipalli	Annamayya	Annamayya	Andhra Pradesh	Andhra Pradesh	14.2700	79.1013	12318
10770623	Nakkapalle	Nakkapalle	Anakapalli	Anakapalli	Andhra Pradesh	Andhra Pradesh	17.4079	82.7166	7603
10768069	Nallamadu	Nallamadu	Eluru	Eluru	Andhra Pradesh	Andhra Pradesh	16.8802	81.3549	8164
1261960	Nandigama	Nandigama	NTR	NTR	Andhra Pradesh	Andhra Pradesh	16.7717	80.2860	38219
1261957	Nandikotkur	Nandikotkur	Nandyal	Nandyal	Andhra Pradesh	Andhra Pradesh	15.8567	78.2657	45343
1261927	Nandyal	Nandyal	Nandyal	Nandyal	Andhra Pradesh	Andhra Pradesh	15.4780	78.4836	211424
1261853	Narasannapeta	Narasannapeta	Srikakulam	Srikakulam	Andhra Pradesh	Andhra Pradesh	18.4143	84.0446	26280
1261852	Narasapur	नरसापुरं मण्डल	West Godavari	West Godavari	Andhra Pradesh	Andhra Pradesh	16.4342	81.6984	59306
1261848	Narasaraopet	नरसरावुपेट	Palnadu	Palnadu	Andhra Pradesh	Andhra Pradesh	16.2349	80.0493	117489
1261844	Narasingapuram	Narasingapuram	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.6076	79.3165	10875
10849382	Narayanapuram	Narayanapuram	Anantapur	Anantapur	Andhra Pradesh	Andhra Pradesh	14.7040	77.5780	14227
1261832	Narayanavanam	Narayanavanam	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.4256	79.5888	11432""",
        """1261748	Narsipatnam	Narsipatnam	Anakapalli	Anakapalli	Andhra Pradesh	Andhra Pradesh	17.6671	82.6124	33757
1261567	Nayudupet	Nayudupet	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.9074	79.8946	45769
1261531	Nellimarla	Nellimarla	Vizianagaram District	Vizianagaram District	Andhra Pradesh	Andhra Pradesh	18.1562	83.4473	20498
1261529	Nellore	नेल्लूरु-नगरम्	Nellore	Nellore	Andhra Pradesh	Andhra Pradesh	14.4499	79.9870	547621
1261446	Nidadavole	Nidadavole	East Godavari	East Godavari	Andhra Pradesh	Andhra Pradesh	16.9057	81.6722	44173
1261110	Nuzvid	Nuzvid	Eluru	Eluru	Andhra Pradesh	Andhra Pradesh	16.7885	80.8459	58590
1261045	Ongole	ओंगोल	Prakasam	Prakasam	Andhra Pradesh	Andhra Pradesh	15.5036	80.0445	208344
1260830	Pakala	Pakala	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.4490	79.1149	24680
1260792	Palakollu	Palakollu	West Godavari	West Godavari	Andhra Pradesh	Andhra Pradesh	16.5167	81.7300	81199
1260771	Palasa	Palasa	Srikakulam	Srikakulam	Andhra Pradesh	Andhra Pradesh	18.7726	84.4101	65833
1260702	Palkonda	Palkonda	Parvathipuram Manyam	Parvathipuram Manyam	Andhra Pradesh	Andhra Pradesh	18.6037	83.7557	29378
1260674	Palmaner	Palmaner	Chittoor	Chittoor	Andhra Pradesh	Andhra Pradesh	13.2000	78.7472	54035
1260615	Pamuru	Pamuru	Prakasam	Prakasam	Andhra Pradesh	Andhra Pradesh	15.0963	79.4117	20000
10849562	Papampeta	Papampeta	Anantapur	Anantapur	Andhra Pradesh	Andhra Pradesh	14.6855	77.5780	13850
1260222	Parvatipuram	Parvatipuram	Parvathipuram Manyam	Parvathipuram Manyam	Andhra Pradesh	Andhra Pradesh	18.7839	83.4257	53844
1260067	Patrapur	Patrapur	Andhra Pradesh	Andhra Pradesh	Andhra Pradesh	Andhra Pradesh	19.1320	84.5704	6059
7303913	Pavuluru	Pavuluru	Bapatla	Bapatla	Andhra Pradesh	Andhra Pradesh	15.8529	80.1647	10524
7302842	Payakaraopeta	Payakaraopeta	Anakapalli	Anakapalli	Andhra Pradesh	Andhra Pradesh	17.3678	82.5683	27001
1259986	Pedana	Pedana	Krishna	Krishna	Andhra Pradesh	Andhra Pradesh	16.2558	81.1438	30721
12261433	Pedda bhogili	Pedda bhogili	Parvathipuram Manyam	Parvathipuram Manyam	Andhra Pradesh	Andhra Pradesh	18.6612	83.3784	6733
10770306	Peddaboddepalle	Peddaboddepalle	Anakapalli	Anakapalli	Andhra Pradesh	Andhra Pradesh	17.6606	82.6296	12781
1259954	Peddapuram	Peddapuram	Kakinada	Kakinada	Andhra Pradesh	Andhra Pradesh	17.0770	82.1384	49477
1259907	Penugonda	Penugonda	West Godavari	West Godavari	Andhra Pradesh	Andhra Pradesh	16.6536	81.7455	23654
1259905	Penukonda	Penukonda	Sri Sathya Sai	Sri Sathya Sai	Andhra Pradesh	Andhra Pradesh	14.0829	77.5947	20220
13156758	Perur	Perur	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.6188	79.3825	11127
1259773	Phirangipuram	Phirangipuram	Guntur	Guntur	Andhra Pradesh	Andhra Pradesh	16.2908	80.2623	17335
1259704	Piduguralla	Piduguralla	Palnadu	Palnadu	Andhra Pradesh	Andhra Pradesh	16.4793	79.8863	63103
1259689	Pileru	Pileru	Annamayya	Annamayya	Andhra Pradesh	Andhra Pradesh	13.6558	78.9385	41489
1259562	Pippara	Pippara	Eluru	Eluru	Andhra Pradesh	Andhra Pradesh	16.7167	81.5500	8581
1259508	Pithapuram	Pithapuram	Kakinada	Kakinada	Andhra Pradesh	Andhra Pradesh	17.1168	82.2528	54859
1259478	Podili	Podili	Prakasam	Prakasam	Andhra Pradesh	Andhra Pradesh	15.6064	79.6149	31145
1259444	Polavaram	Polavaram	Eluru	Eluru	Andhra Pradesh	Andhra Pradesh	17.2475	81.6437	43710
10787782	Ponduru	Ponduru	Srikakulam	Srikakulam	Andhra Pradesh	Andhra Pradesh	18.3496	83.7565	12640
7302844	Ponnur	Ponnur	Guntur	Guntur	Andhra Pradesh	Andhra Pradesh	16.0711	80.5494	59913
1259408	Ponnuru	Ponnuru	Guntur	Guntur	Andhra Pradesh	Andhra Pradesh	16.0655	80.5520	57170
10778956	Poranki	Poranki	Krishna	Krishna	Andhra Pradesh	Andhra Pradesh	16.4777	80.7075	25545
13156762	Prasadampadu	Prasadampadu	NTR	NTR	Andhra Pradesh	Andhra Pradesh	16.6122	80.6844	13941
1259312	Proddatur	Proddatur	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.7502	78.5481	177797
1259264	Pulivendla	Pulivendla	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.4214	78.2250	65706
1259228	Punganuru	Punganuru	Chittoor	Chittoor	Andhra Pradesh	Andhra Pradesh	13.3667	78.5719	54746
6621344	Puttaparthi	पुट्टपर्ति मण्डल	Sri Sathya Sai	Sri Sathya Sai	Andhra Pradesh	Andhra Pradesh	14.1652	77.8117	9000
1259123	Puttur	Puttur	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.4419	79.5531	54092
1258932	Rajamahendravaram	Rajamahendravaram	East Godavari	East Godavari	Andhra Pradesh	Andhra Pradesh	17.0052	81.7778	376333
1258756	Ramachandrapuram	Ramachandrapuram	Konaseema	Konaseema	Andhra Pradesh	Andhra Pradesh	16.8364	82.0287	43657
7302846	Ramanayyapeta	Ramanayyapeta	Kakinada	Kakinada	Andhra Pradesh	Andhra Pradesh	16.9452	82.2385	28369
1258724	Ramapuram	Ramapuram	Nandyal	Nandyal	Andhra Pradesh	Andhra Pradesh	15.2875	77.8672	5961
1258726	Ramapuram	Ramapuram	Chittoor	Chittoor	Andhra Pradesh	Andhra Pradesh	13.1009	79.1841	31169
11268958	Ramapuram	Ramapuram	Nandyal	Nandyal	Andhra Pradesh	Andhra Pradesh	15.1382	78.1160	6614
13156768	Rameswaram	Rameswaram	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.7401	78.5426	19483
1274021	Rampachodavaram	Rampachodavaram	Alluri Sitharama Raju	Alluri Sitharama Raju	Andhra Pradesh	Andhra Pradesh	17.4409	81.7756	25074
1258393	Rasapudipalem	Rasapudipalem	Visakhapatnam	Visakhapatnam	Andhra Pradesh	Andhra Pradesh	17.7331	83.3162	1728128
1258291	Rayachoti	Rayachoti	Annamayya	Annamayya	Andhra Pradesh	Andhra Pradesh	14.0572	78.7506	91234
1258290	Rayadrug	Rayadrug	Anantapur	Anantapur	Andhra Pradesh	Andhra Pradesh	14.6997	76.8524	61749
1258270	Razam	Razam	Vizianagaram District	Vizianagaram District	Andhra Pradesh	Andhra Pradesh	18.4491	83.6596	42197
1258922	Razampeta	Razampeta	Annamayya	Annamayya	Andhra Pradesh	Andhra Pradesh	14.1954	79.1590	54050
1258269	Razole	Razole	Konaseema	Konaseema	Andhra Pradesh	Andhra Pradesh	16.4761	81.8391	14204
1258213	Renigunta	रेणिगुंट मण्डल	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.6514	79.5126	26031
1258201	Repalle	रेपल्ले मण्डल	Bapatla	Bapatla	Andhra Pradesh	Andhra Pradesh	16.0184	80.8296	50866
12261414	S. Rayavaram	S. Rayavaram	Anakapalli	Anakapalli	Andhra Pradesh	Andhra Pradesh	17.4546	82.8062	6568
1257587	Salur	Salur	Parvathipuram Manyam	Parvathipuram Manyam	Andhra Pradesh	Andhra Pradesh	18.5172	83.2055	50206
1257565	Samalkot	Samalkot	Kakinada	Kakinada	Andhra Pradesh	Andhra Pradesh	17.0568	82.1764	56864
10767340	Sanivarapupeta	Sanivarapupeta	Eluru	Eluru	Andhra Pradesh	Andhra Pradesh	16.7305	81.0777	8142
1257001	Sattenapalle	Sattenapalle	Palnadu	Palnadu	Andhra Pradesh	Andhra Pradesh	16.3938	80.1522	56721
12261432	Seethanagaram	Seethanagaram	East Godavari	East Godavari	Andhra Pradesh	Andhra Pradesh	17.1767	81.6925	7816
1256176	Singarayakonda	Singarayakonda	Prakasam	Prakasam	Andhra Pradesh	Andhra Pradesh	15.2305	80.0279	19400
10849677	Somandepalle	Somandepalle	Sri Sathya Sai	Sri Sathya Sai	Andhra Pradesh	Andhra Pradesh	14.0077	77.6085	18895
1255816	Sompeta	Sompeta	Srikakulam	Srikakulam	Andhra Pradesh	Andhra Pradesh	18.9442	84.5845	18778
1255647	Srikakulam	श्रीकाकुलम	Srikakulam	Srikakulam	Andhra Pradesh	Andhra Pradesh	18.2989	83.8975	137944
9408449	Srikalahasti	कालाहस्ती मंदिर	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.7551	79.7014	80056
13156766	Sriramnagar	Sriramnagar	Vizianagaram District	Vizianagaram District	Andhra Pradesh	Andhra Pradesh	18.2833	83.5342	18893
1255621	Srisailain	Srisailain	Nandyal	Nandyal	Andhra Pradesh	Andhra Pradesh	16.0722	78.8682	24142
13156770	Srisailam Project RFC Township	Srisailam Project RFC Township	Nandyal	Nandyal	Andhra Pradesh	Andhra Pradesh	16.0733	78.8741	21452
1255483	Suluru	Suluru	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.7000	80.0167	38065
13645558	Survepalle Bit ? II	Survepalle Bit ? II	Nellore	Nellore	Andhra Pradesh	Andhra Pradesh	14.2694	79.9620	5129
13156772	Suryaraopeta	Suryaraopeta	Kakinada	Kakinada	Andhra Pradesh	Andhra Pradesh	16.9996	82.2232	24112
13156749	Tada Khandrika	Tada Khandrika	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.5885	80.0337	6123
1255265	Tadepalle	Tadepalle	Guntur	Guntur	Andhra Pradesh	Andhra Pradesh	16.4833	80.6000	64149
1255264	Tadepalligudem	Tadepalligudem	West Godavari	West Godavari	Andhra Pradesh	Andhra Pradesh	16.8147	81.5272	112655
10778957	Tadigadapa	Tadigadapa	Krishna	Krishna	Andhra Pradesh	Andhra Pradesh	16.4713	80.6970	17462
1255254	Tadpatri	Tadpatri	Anantapur	Anantapur	Andhra Pradesh	Andhra Pradesh	14.9083	78.0103	108171
1254953	Tanuku	तणुकु मण्डल	West Godavari	West Godavari	Andhra Pradesh	Andhra Pradesh	16.7544	81.6814	77962
1254794	Tekkali	Tekkali	Srikakulam	Srikakulam	Andhra Pradesh	Andhra Pradesh	18.6057	84.2355	28631
1254757	Thenali	Thenali	Guntur	Guntur	Andhra Pradesh	Andhra Pradesh	16.2425	80.6398	164937
13156761	Thummalamenta	Thummalamenta	Nandyal	Nandyal	Andhra Pradesh	Andhra Pradesh	15.0276	78.0235	12373
13156771	Tiruchanur	Tiruchanur	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.6073	79.4486	22963
1254373	Tirumala	Tirumala	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.6833	79.3500	18013
1254360	Tirupati	तिरुपति	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.6355	79.4199	295323
13156775	Tirupati NMA	Tirupati NMA	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.6323	79.4857	37968
1254054	Tuni	Tuni	Kakinada	Kakinada	Andhra Pradesh	Andhra Pradesh	17.3590	82.5461	53425
10768114	Unguturu	Unguturu	Eluru	Eluru	Andhra Pradesh	Andhra Pradesh	16.8220	81.4240	14280
1253698	Uravakonda	Uravakonda	Anantapur	Anantapur	Andhra Pradesh	Andhra Pradesh	14.9435	77.2549	35565
13156750	Vaddeswaram	Vaddeswaram	Guntur	Guntur	Andhra Pradesh	Andhra Pradesh	16.4473	80.6127	6275
1253578	Vadlapudi	Vadlapudi	Nellore	Nellore	Andhra Pradesh	Andhra Pradesh	14.3112	79.8043	17881
1253251	Venkatagiri	Venkatagiri	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.9601	79.5803	52688
1253242	Vepagunta	Vepagunta	Visakhapatnam	Visakhapatnam	Andhra Pradesh	Andhra Pradesh	17.7784	83.2158	26881
11269032	Veparala	Veparala	YSR district	YSR district	Andhra Pradesh	Andhra Pradesh	14.8572	78.3481	6712
1253220	Vetapalem	Vetapalem	Bapatla	Bapatla	Andhra Pradesh	Andhra Pradesh	15.7850	80.3066	38671
1253184	Vijayawada	विजयवाड़ा	NTR	NTR	Andhra Pradesh	Andhra Pradesh	16.5074	80.6466	1143232
11424018	Vinnamala	Vinnamala	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.9074	79.9086	20924
1253150	Vinukonda	Vinukonda	Palnadu	Palnadu	Andhra Pradesh	Andhra Pradesh	16.0531	79.7396	62550
1253102	Visakhapatnam	विशाखपट्टणम्	Visakhapatnam	Visakhapatnam	Andhra Pradesh	Andhra Pradesh	17.6801	83.2016	1063178
1253084	Vizianagaram	विजयनगरम	Vizianagaram District	Vizianagaram District	Andhra Pradesh	Andhra Pradesh	18.1169	83.4115	228720
1253077	Vuyyuru	Vuyyuru	Krishna	Krishna	Andhra Pradesh	Andhra Pradesh	16.3631	80.8441	36755
1252795	Yanam	Yanam	East Godavari	East Godavari	Andhra Pradesh	Andhra Pradesh	16.7331	82.2136	55626
7302853	Yanamalakuduru	Yanamalakuduru	Krishna	Krishna	Andhra Pradesh	Andhra Pradesh	16.4853	80.6675	34177
13156757	Yenumalapalle	Yenumalapalle	Sri Sathya Sai	Sri Sathya Sai	Andhra Pradesh	Andhra Pradesh	14.1442	77.8169	10482
13156755	Yerrabalem	Yerrabalem	Tirupati	Tirupati	Andhra Pradesh	Andhra Pradesh	13.7046	80.0186	7803
7180617	vadlamuru	vadlamuru	Kakinada	Kakinada	Andhra Pradesh	Andhra Pradesh	17.0954	82.1656	10000
1278969	Along	Along	West Siang	West Siang	Arunachal Pradesh	Arunachal Pradesh	28.1695	94.8006	18425
1275334	Bomdila	बॉमडिला	West Kameng	West Kameng	Arunachal Pradesh	Arunachal Pradesh	27.2647	92.4247	8370
11186352	Changlang	Changlang	Changlang	Changlang	Arunachal Pradesh	Arunachal Pradesh	27.1318	95.7349	6236
8432290	Daporijo	दपोरिजो	Upper Subansiri	Upper Subansiri	Arunachal Pradesh	Arunachal Pradesh	27.9911	94.2296	13405
12523868	Deomali	Deomali	Tirap	Tirap	Arunachal Pradesh	Arunachal Pradesh	27.1931	95.4672	6648
1269655	Itanagar	इटानगरम्	Papum Pare	Papum Pare	Arunachal Pradesh	Arunachal Pradesh	27.0869	93.6099	59490
1268902	Jining	Jining	West Siang	West Siang	Arunachal Pradesh	Arunachal Pradesh	28.2163	94.8539	20684
1266668	Khonsa	खोन्सा	Tirap	Tirap	Arunachal Pradesh	Arunachal Pradesh	27.0167	95.5667	10187
1263073	Miao	Miao	Changlang	Changlang	Arunachal Pradesh	Arunachal Pradesh	27.4933	96.1812	5841
7302855	Naharlagun	नहार्लगुन	Papum Pare	Papum Pare	Arunachal Pradesh	Arunachal Pradesh	27.1047	93.6952	36158
11184668	Namsai	Namsai	Namsai	Namsai	Arunachal Pradesh	Arunachal Pradesh	27.6690	95.8640	14246
1260206	Pasighat	Pasighat	East Siang	East Siang	Arunachal Pradesh	Arunachal Pradesh	28.0663	95.3268	25581
9794231	Roing	Roing	Lower Dibang Valley	Lower Dibang Valley	Arunachal Pradesh	Arunachal Pradesh	28.1432	95.8447	11389
12524323	Seppa	Seppa	East Kameng	East Kameng	Arunachal Pradesh	Arunachal Pradesh	27.3617	93.0399	18350
12165950	Shi Yomi	Shi Yomi	Shi Yomi	Shi Yomi	Arunachal Pradesh	Arunachal Pradesh	28.5300	94.3732	13310
1255236	Taipi Duidam	Taipi Duidam	Changlang	Changlang	Arunachal Pradesh	Arunachal Pradesh	27.2912	96.0437	7151
1254832	Tawang Town	तवांग	Tawang	Tawang	Arunachal Pradesh	Arunachal Pradesh	27.5742	91.7950	11202
1254709	Tezu	Tezu	Lohit District	Lohit District	Arunachal Pradesh	Arunachal Pradesh	27.9126	96.1288	18184
9782260	Yingkiong	Yingkiong	Upper Siang	Upper Siang	Arunachal Pradesh	Arunachal Pradesh	28.6104	95.0475	6540
1252668	Ziro	Ziro	Lower Subansiri	Lower Subansiri	Arunachal Pradesh	Arunachal Pradesh	27.5950	93.8385	13893
1279407	Abhayapuri	Abhayapuri	Bongaigaon	Bongaigaon	Assam	Assam	26.3225	90.6853	15847
13156867	Ambicapur Pt VI	Ambicapur Pt VI	Cachar	Cachar	Assam	Assam	24.7826	92.7892	7971
13156898	Ambicapur Pt VIII	Ambicapur Pt VIII	Cachar	Cachar	Assam	Assam	24.8209	92.7754	11691
13156903	Ambikapur Part-X	Ambikapur Part-X	Cachar	Cachar	Assam	Assam	24.7993	92.7920	14283
1278796	Amguri	Amguri	Sibsagar	Sibsagar	Assam	Assam	26.8148	94.5261	8494
1278787	Amingaon	आमिनगाँव	Kamrup	Kamrup	Assam	Assam	26.1849	91.6786	8855
13156860	Asudubi	Asudubi	Goalpara	Goalpara	Assam	Assam	26.0232	90.6658	7356
12523246	Azara	Azara	Kamrup Metropolitan	Kamrup Metropolitan	Assam	Assam	26.1241	91.6116	8780
1278008	Badarpur	Badarpur	Hailakandi	Hailakandi	Assam	Assam	24.8685	92.5961	13298
13156881	Badarpur Railway Town	Badarpur Railway Town	Karimganj	Karimganj	Assam	Assam	24.8711	92.5704	8882
13156854	Bahbari Gaon	Bahbari Gaon	Tinsukia	Tinsukia	Assam	Assam	27.4806	95.3263	6821
13156850	Bali Koria	Bali Koria	Nalbari	Nalbari	Assam	Assam	26.4393	91.4225	6359
13156863	Bamun Sualkuchi	Bamun Sualkuchi	Kamrup	Kamrup	Assam	Assam	26.1683	91.5817	7628
1277321	Bangaon	Bangaon	Nalbari	Nalbari	Assam	Assam	26.4167	91.3333	5873
13156865	Barika Chuburi	Barika Chuburi	Sonitpur	Sonitpur	Assam	Assam	26.6363	92.8085	7911
1276869	Barpathar	Barpathar	Golaghat	Golaghat	Assam	Assam	26.2871	93.8884	7657
1276867	Barpeta	बारपेटा	Barpeta	Barpeta	Assam	Assam	26.3229	91.0063	48824
7302849	Barpeta Road	बरपेटा रोड	Barpeta	Barpeta	Assam	Assam	26.5028	90.9694	35571
13156831	Barua Bari Gaon	Barua Bari Gaon	Kamrup Metropolitan	Kamrup Metropolitan	Assam	Assam	26.1180	91.9656	5444
1276728	Basugaon	Basugaon	Chirang	Chirang	Assam	Assam	26.4674	90.4195	13849
13156857	Batarashi	Batarashi	Karimganj	Karimganj	Assam	Assam	24.8694	92.3349	7001
13156877	Belsor	Belsor	Nalbari	Nalbari	Assam	Assam	26.3818	91.3516	8523""",
        """13156885	Bhalukdubi	Bhalukdubi	Goalpara	Goalpara	Assam	Assam	26.1575	90.6131	9636
13156887	Bhuragaon Rev. Town	Bhuragaon Rev. Town	Morigaon	Morigaon	Assam	Assam	26.4038	92.2390	9845
8985727	Bihpuria	Bihpuria	Lakhimpur	Lakhimpur	Assam	Assam	27.0169	93.9150	12016
1275713	Bihpuriagaon	Bihpuriagaon	Lakhimpur	Lakhimpur	Assam	Assam	27.0172	93.9167	11780
1275682	Bijni	Bijni	Chirang	Chirang	Assam	Assam	26.4959	90.7030	13257
1275641	Bilasipara	Bilasipara	Dhubri	Dhubri	Assam	Assam	26.2328	90.2341	37739
8541454	Biswanath Chariali	Biswanath Chariali	Biswanath	Biswanath	Assam	Assam	26.7258	93.1466	19145
13156873	Bohari	Bohari	Barpeta	Barpeta	Assam	Assam	26.2544	91.1391	8264
1275364	Bokajan	Bokajan	Karbi Anglong	Karbi Anglong	Assam	Assam	26.0213	93.7794	19877
1275363	Bokakhat	Bokakhat	Golaghat	Golaghat	Assam	Assam	26.6402	93.6005	10143
1275321	Bongaigaon	Bongaigaon	Bongaigaon	Bongaigaon	Assam	Assam	26.4770	90.5581	67322
13156827	Borgolai Grant No.11	Borgolai Grant No.11	Tinsukia	Tinsukia	Assam	Assam	27.2870	95.7155	5241
13156874	Borpukhuri	Borpukhuri	Hojai	Hojai	Assam	Assam	26.0155	92.8452	8318
1274954	Chabua	Chabua	Dibrugarh	Dibrugarh	Assam	Assam	27.4825	95.1745	8966
13156840	Chalantapara Pt IV	Chalantapara Pt IV	Bongaigaon	Bongaigaon	Assam	Assam	26.2618	90.5849	5744
13156824	Chandrapur Baghicha	Chandrapur Baghicha	Kamrup Metropolitan	Kamrup Metropolitan	Assam	Assam	26.2377	91.9291	5106
1274647	Changsari	Changsari	Kamrup	Kamrup	Assam	Assam	26.2643	91.6839	5354
13156891	Chapakhowa Town	Chapakhowa Town	Tinsukia	Tinsukia	Assam	Assam	27.9153	95.7664	10305
1274618	Chapar	Chapar	Dhubri	Dhubri	Assam	Assam	26.2727	90.4456	20322
13156897	Chapra	Chapra	Karimganj	Karimganj	Assam	Assam	24.8704	92.5579	11220
13156823	Charingia Gaon	Charingia Gaon	Jorhat	Jorhat	Assam	Assam	26.7334	94.1459	5094
13156872	Chatibor Gaon	Chatibor Gaon	Chirang	Chirang	Assam	Assam	26.5181	90.5229	8231
13156882	Chekonidhara	Chekonidhara	Jorhat	Jorhat	Assam	Assam	26.7350	94.2113	9026
13156849	Chota Haibor	Chota Haibor	Nagaon	Nagaon	Assam	Assam	26.3314	92.6943	6315
13156875	Dahali	Dahali	Kamrup	Kamrup	Assam	Assam	26.0969	91.4984	8397
1273166	Dergaon	देरगाँव	Golaghat	Golaghat	Assam	Assam	26.7000	93.9667	20059
1273040	Dhakuakhana	Dhakuakhana	Lakhimpur	Lakhimpur	Assam	Assam	27.2011	94.4571	13502
8740271	Dharapur	Dharapur	Kamrup Metropolitan	Kamrup Metropolitan	Assam	Assam	26.1495	91.6420	8095
1272790	Dhekiajuli	Dhekiajuli	Sonitpur	Sonitpur	Assam	Assam	26.7037	92.4781	21579
1272783	Dhemaji	Dhemaji	Dhemaji	Dhemaji	Assam	Assam	27.4833	94.5833	13058
1272768	Dhing	ढिंग	Nagaon	Nagaon	Assam	Assam	26.4679	92.4734	20826
1272694	Dhubri	धुबरी	Dhubri	Dhubri	Assam	Assam	26.0186	89.9856	63388
1272648	Dibrugarh	डिब्रुगर-नगरम्	Dibrugarh	Dibrugarh	Assam	Assam	27.4799	94.9084	145488
13156806	Digaru Gaon	Digaru Gaon	Kamrup Metropolitan	Kamrup Metropolitan	Assam	Assam	26.1557	91.9870	5771
1272629	Digboi	Digboi	Tinsukia	Tinsukia	Assam	Assam	27.3932	95.6184	21736
13156902	Digboi Oil Town	Digboi Oil Town	Tinsukia	Tinsukia	Assam	Assam	27.3885	95.6189	12726
13156828	Digheli	Digheli	Nalbari	Nalbari	Assam	Assam	26.4401	91.4563	5285
11185242	Dimaruguri	Dimaruguri	Nagaon	Nagaon	Assam	Assam	26.3452	92.7149	10235
1272525	Diphu	Diphu	Karbi Anglong	Karbi Anglong	Assam	Assam	25.8434	93.4312	61797
1272508	Dispur	दिसपुर	Kamrup Metropolitan	Kamrup Metropolitan	Assam	Assam	26.1356	91.8007	10812
8985720	Doboka	Doboka	Hojai	Hojai	Assam	Assam	26.1165	92.8637	13118
13156832	Dokmoka	Dokmoka	Karbi Anglong	Karbi Anglong	Assam	Assam	26.2103	93.0517	5478
11185171	Donkamokam	Donkamokam	West Karbi Anglong	West Karbi Anglong	Assam	Assam	25.9334	92.7074	9116
9034984	Dudpatil I	Dudpatil I	Cachar	Cachar	Assam	Assam	24.9109	92.7904	5083
1272259	Duliajan	दुलियाजान	Dibrugarh	Dibrugarh	Assam	Assam	27.3604	95.3181	28626
13156908	Duliajan Oil Town	Duliajan Oil Town	Dibrugarh	Dibrugarh	Assam	Assam	27.3578	95.3141	28626
1272242	Dum Duma	Dum Duma	Tinsukia	Tinsukia	Assam	Assam	27.5688	95.5566	21706
13156883	Durga Nagar Part-V	Durga Nagar Part-V	Cachar	Cachar	Assam	Assam	24.8815	92.8821	9051
13156844	Forest Village Lakhipathar	Forest Village Lakhipathar	Tinsukia	Tinsukia	Assam	Assam	27.4533	95.5813	6129
1271453	Gauripur	Gauripur	Dhubri	Dhubri	Assam	Assam	26.0833	89.9612	25124
13156896	Gerimari Chapori	Gerimari Chapori	Darrang	Darrang	Assam	Assam	26.4278	92.0251	11004
1271151	Goalpara	Goalpara	Goalpara	Goalpara	Assam	Assam	26.1767	90.6263	53430
13156901	Gobindapur	Gobindapur	Goalpara	Goalpara	Assam	Assam	26.1633	90.5927	11863
1271074	Gohpur	Gohpur	Biswanath	Biswanath	Assam	Assam	26.8818	93.6156	12223
1271050	Golaghat	Golaghat	Golaghat	Golaghat	Assam	Assam	26.5117	93.9595	41989
13156886	Golaghatia Basti	Golaghatia Basti	Hojai	Hojai	Assam	Assam	25.9925	92.8640	9809
1271047	Golakganj	Golakganj	Dhubri	Dhubri	Assam	Assam	26.1022	89.8227	8244
1270888	Goshaingaon	Goshaingaon	Kokrajhar	Kokrajhar	Assam	Assam	26.4395	89.9631	13933
13156895	Gutlong Gaon	Gutlong Gaon	Sonitpur	Sonitpur	Assam	Assam	26.6534	92.8161	10900
1271476	Guwahati	गुवहाटी	Kamrup Metropolitan	Kamrup Metropolitan	Assam	Assam	26.1844	91.7458	962334
1270543	Haflong	Haflong	Dima Hasao District	Dima Hasao District	Assam	Assam	25.1648	93.0174	43756
1270530	Hailakandi	Hailakandi	Hailakandi	Hailakandi	Assam	Assam	24.6839	92.5610	33637
1270522	Hajo	Hajo	Kamrup	Kamrup	Assam	Assam	26.2452	91.5252	15977
12523259	Hamren	Hamren	West Karbi Anglong	West Karbi Anglong	Assam	Assam	25.8470	92.5741	8747
1269993	Hojai	Hojai	Hojai	Hojai	Assam	Assam	26.0028	92.8560	36869
1269927	Howli	Howli	Barpeta	Barpeta	Assam	Assam	26.4224	90.9800	18301
13156830	Howraghat	Howraghat	Karbi Anglong	Karbi Anglong	Assam	Assam	26.1091	93.0333	5443
13156864	Irongmara	Irongmara	Cachar	Cachar	Assam	Assam	24.6890	92.7422	7685
13156906	Jagiroad	Jagiroad	Morigaon	Morigaon	Assam	Assam	26.1202	92.1977	17739
13156851	Jalah	Jalah	Kamrup	Kamrup	Assam	Assam	26.2379	91.7198	6468
1269288	Jamunamukh	Jamunamukh	Hojai	Hojai	Assam	Assam	26.1015	92.7426	7377
13156880	Jhagra Pt.III	Jhagra Pt.III	Dhubri	Dhubri	Assam	Assam	26.0399	89.9592	8838
1268820	Jorhat	Jorhat	Jorhat	Jorhat	Assam	Assam	26.7575	94.2031	126736
13156888	Kahi Kuchi	Kahi Kuchi	Kamrup Metropolitan	Kamrup Metropolitan	Assam	Assam	26.1012	91.5990	9917
13156834	Kakaya	Kakaya	Nalbari	Nalbari	Assam	Assam	26.3644	91.3433	5550
1268505	Kalaigaon	Kalaigaon	Udalguri	Udalguri	Assam	Assam	26.5741	91.9761	5112
13156889	Kamalabaria N.C.	Kamalabaria N.C.	Jorhat	Jorhat	Assam	Assam	26.7685	94.1930	10071
13156893	Kampur Town	Kampur Town	Nagaon	Nagaon	Assam	Assam	26.1595	92.6586	10371
13156846	Kanakpur I	Kanakpur I	Cachar	Cachar	Assam	Assam	24.7950	92.8061	6219
13156884	Kanakpur Part-II	Kanakpur Part-II	Cachar	Cachar	Assam	Assam	24.8003	92.8036	9519
13156861	Kanisail Pt I	Kanisail Pt I	Karimganj	Karimganj	Assam	Assam	24.8551	92.3700	7358
1267758	Karimganj	Karimganj	Karimganj	Karimganj	Assam	Assam	24.8692	92.3554	56854
13156845	Katirail T.E.	Katirail T.E.	Cachar	Cachar	Assam	Assam	24.9087	92.5803	6182
13156890	Khaira Bari	Khaira Bari	Barpeta	Barpeta	Assam	Assam	26.5108	90.9689	10210
13156833	Kharijapikon	Kharijapikon	Goalpara	Goalpara	Assam	Assam	26.0328	90.6671	5550
1266862	Kharupatia	Kharupatia	Darrang	Darrang	Assam	Assam	26.5184	92.1472	18599
13156862	Kochpara	Kochpara	Kamrup	Kamrup	Assam	Assam	26.0890	91.5318	7540
1266330	Kokrajhar	कॊक्राझार्	Kokrajhar	Kokrajhar	Assam	Assam	26.4011	90.2729	34136
13156869	Kumar Kaibarta Gaon	Kumar Kaibarta Gaon	Jorhat	Jorhat	Assam	Assam	26.7509	94.2365	8056
13156829	Lakhi Nepali	Lakhi Nepali	Dhemaji	Dhemaji	Assam	Assam	27.8330	95.2239	5348
1265239	Lakhipur	Lakhipur	Goalpara	Goalpara	Assam	Assam	26.0300	90.3061	15633
1265240	Lakhipur	Lakhipur	Cachar	Cachar	Assam	Assam	24.7928	93.0091	12871
1265190	Lala	Lala	Hailakandi	Hailakandi	Assam	Assam	24.5542	92.6159	11771
12523448	Lanka	Lanka	Hojai	Hojai	Assam	Assam	25.9291	92.9486	36805
13156822	Lido Tikok	Lido Tikok	Tinsukia	Tinsukia	Assam	Assam	27.2880	95.7358	5091
13156900	Lido Town	Lido Town	Tinsukia	Tinsukia	Assam	Assam	27.2940	95.7417	11717
7302859	Lumding Railway Colony	Lumding Railway Colony	Hojai	Hojai	Assam	Assam	25.7490	93.1700	31347
1264331	Mahur	Mahur	Dima Hasao District	Dima Hasao District	Assam	Assam	25.1831	93.1134	7176
1264322	Maibong	Maibong	Dima Hasao District	Dima Hasao District	Assam	Assam	25.3012	93.1381	8364
13156859	Mairabari Town	Mairabari Town	Morigaon	Morigaon	Assam	Assam	26.4536	92.4227	7177
13156871	Majgaon	Majgaon	Sonitpur	Sonitpur	Assam	Assam	26.6525	92.7910	8154
1264196	Makum	Makum	Tinsukia	Tinsukia	Assam	Assam	27.4865	95.4365	16923
1263787	Mangaldai	Mangaldai	Darrang	Darrang	Assam	Assam	26.4421	92.0305	25989
1263532	Margherita	Margherita	Tinsukia	Tinsukia	Assam	Assam	27.2848	95.6680	26914
1263522	Mariani	Mariani	Jorhat	Jorhat	Assam	Assam	26.6573	94.3153	23640
13156838	Mohmaiki	Mohmaiki	Golaghat	Golaghat	Assam	Assam	26.6357	93.6294	5639
13156876	Moran Town	Moran Town	Dibrugarh	Dibrugarh	Assam	Assam	27.1874	94.9147	8434
1262787	Moranha	मोरन्हत	Dibrugarh	Dibrugarh	Assam	Assam	27.1873	94.9156	7136
7302854	Morigaon	Morigaon	Morigaon	Morigaon	Assam	Assam	26.2491	92.3476	29164
13156892	Morongial	Morongial	Nagaon	Nagaon	Assam	Assam	26.3326	92.6835	10318
13156821	Mosli Pt I	Mosli Pt I	Karimganj	Karimganj	Assam	Assam	24.8595	92.4775	5087
1261163	Nagaon	Nagaon	Nagaon	Nagaon	Assam	Assam	26.3500	92.6667	121628
11203604	Nahira	Nahira	Kamrup	Kamrup	Assam	Assam	26.1093	91.4704	11790
1262140	Nahorkatiya	Nahorkatiya	Dibrugarh	Dibrugarh	Assam	Assam	27.2860	95.3280	18937
1262078	Nalbari	Nalbari	Nalbari	Nalbari	Assam	Assam	26.4394	91.4404	27839
1262013	Namrup	Namrup	Dibrugarh	Dibrugarh	Assam	Assam	27.1940	95.3193	18432
12524102	Naryanpur	Naryanpur	Lakhimpur	Lakhimpur	Assam	Assam	26.9501	93.8577	6001
13156820	Naubaisa Goan	Naubaisa Goan	Jorhat	Jorhat	Assam	Assam	26.7955	94.2159	5015
1261563	Nazira	Nazira	Sibsagar	Sibsagar	Assam	Assam	26.9165	94.7361	14302
13156904	New Bongaigaon Railway Colony	New Bongaigaon Railway Colony	Bongaigaon	Bongaigaon	Assam	Assam	26.4772	90.5360	14896
13156866	Nidanpur Pt-II	Nidanpur Pt-II	Goalpara	Goalpara	Assam	Assam	26.0233	90.3037	7954
13156842	Niz - Mankata	Niz - Mankata	Dibrugarh	Dibrugarh	Assam	Assam	27.4642	94.9213	5924
13156839	Niz Katigorah Pt III	Niz Katigorah Pt III	Cachar	Cachar	Assam	Assam	24.8773	92.5700	5687
13156825	Niz-Bahjani	Niz-Bahjani	Nalbari	Nalbari	Assam	Assam	26.3806	91.4159	5183
13156905	Niz-Hajo	Niz-Hajo	Kamrup	Kamrup	Assam	Assam	26.2494	91.5243	15188
13156837	No.2 Goreswar	No.2 Goreswar	Baksa	Baksa	Assam	Assam	26.5306	91.7251	5631
1261186	North Guwahati	North Guwahati	Kamrup	Kamrup	Assam	Assam	26.1975	91.7202	17516
1261181	North Lakhimpur	उत्तर लखिमपुर	Lakhimpur	Lakhimpur	Assam	Assam	27.2352	94.1036	59841
1261142	Numaligarh	Numaligarh	Golaghat	Golaghat	Assam	Assam	26.6225	93.7223	7386
8018163	Padmabil	Padmabil	Kokrajhar	Kokrajhar	Assam	Assam	26.4363	89.9634	6874
13156841	Parlli Part	Parlli Part	Kamrup	Kamrup	Assam	Assam	26.0995	91.5403	5788
11184586	Pathsala	Pathsala	Bajali	Bajali	Assam	Assam	26.5114	91.1802	11242
13156847	Pub - Dhaniram Pather	Pub - Dhaniram Pather	Hojai	Hojai	Assam	Assam	26.0138	92.8717	6280
1259039	Raha	Raha	Nagaon	Nagaon	Assam	Assam	26.2333	92.5167	11030
1258503	Rangapahar	Rangapahar	Assam	Assam	Assam	Assam	25.8557	93.7052	6673
1258501	Rangapara	Rangapara	Sonitpur	Sonitpur	Assam	Assam	26.8377	92.6688	18739
1258492	Rangia	Rangia	Kamrup	Kamrup	Assam	Assam	26.4493	91.6136	27889
8431462	Rengte	Rengte	Assam	Assam	Assam	Assam	24.4811	92.7586	10554
13156868	Rupahi Town	Rupahi Town	Nagaon	Nagaon	Assam	Assam	26.4197	92.7456	8052
13156899	Salpara Molandubi Pt.-I	Salpara Molandubi Pt.-I	Goalpara	Goalpara	Assam	Assam	26.0283	90.6735	11709
1257298	Sapatgram	Sapatgram	Kokrajhar	Kokrajhar	Assam	Assam	26.3373	90.1236	12163
13156870	Sarbhog	Sarbhog	Barpeta	Barpeta	Assam	Assam	26.4893	90.8843	8112
13156852	Sarpara	Sarpara	Kamrup	Kamrup	Assam	Assam	26.0955	91.5184	6529
11184445	Sarthebari	Sarthebari	Barpeta	Barpeta	Assam	Assam	26.3629	91.2231	6913
7302858	Sarupathar	Sarupathar	Karbi Anglong	Karbi Anglong	Assam	Assam	26.2060	96.8100	9827
12523445	Sarupathar	Sarupathar	Golaghat	Golaghat	Assam	Assam	26.1926	93.8641	9931
13156878	Sarupathar Bengali	Sarupathar Bengali	Dibrugarh	Dibrugarh	Assam	Assam	27.3406	95.3135	8752
1256388	Sibsagar	Sibsagar	Sibsagar	Sibsagar	Assam	Assam	26.9843	94.6378	62104
7302857	Silapathar	सिलापथार	Dhemaji	Dhemaji	Assam	Assam	27.5944	94.7240	25662
1256287	Silchar	शिलचर-नगरम्	Cachar	Cachar	Assam	Assam	24.8273	92.7979	178865""",
        """13156848	Silchar Part-X	Silchar Part-X	Cachar	Cachar	Assam	Assam	24.8173	92.8136	6313
1256255	Simaluguri	शिमलुगुड़ी	Sibsagar	Sibsagar	Assam	Assam	26.9185	94.7568	8286
1255910	Soalkuchi	Soalkuchi	Kamrup	Kamrup	Assam	Assam	26.1681	91.5711	13917
1255788	Sonari	Sonari	Charaideo	Charaideo	Assam	Assam	27.0246	95.0163	19810
1255708	Sorbhog	Sorbhog	Barpeta	Barpeta	Assam	Assam	26.4861	90.8859	7614
13156853	Takhlibilar Pathar	Takhlibilar Pathar	Barpeta	Barpeta	Assam	Assam	26.5004	90.9352	6611
11184398	Tangla	Tangla	Udalguri	Udalguri	Assam	Assam	26.6569	91.9138	17183
13156879	Tarapur Pt VI	Tarapur Pt VI	Cachar	Cachar	Assam	Assam	24.8516	92.7667	8753
13156856	Tarapur VII	Tarapur VII	Cachar	Cachar	Assam	Assam	24.8131	92.7822	6977
13156835	Tegheria	Tegheria	Morigaon	Morigaon	Assam	Assam	26.1286	92.2194	5567
1254734	Teok	Teok	Jorhat	Jorhat	Assam	Assam	26.8320	94.4165	8795
1254710	Tezpur	तेजपुर	Sonitpur	Sonitpur	Assam	Assam	26.6333	92.8000	75540
13156836	Thekashu Pt.-II	Thekashu Pt.-II	Goalpara	Goalpara	Assam	Assam	25.9817	90.7876	5625
1254432	Tinsukia	Tinsukia	Tinsukia	Tinsukia	Assam	Assam	27.4890	95.3599	116322
1254310	Titabar	Titabar	Jorhat	Jorhat	Assam	Assam	26.6014	94.2039	7836
13156907	Titabor Town	Titabor Town	Jorhat	Jorhat	Assam	Assam	26.5919	94.1945	17920
1253977	Udalguri	Udalguri	Udalguri	Udalguri	Assam	Assam	26.7537	92.1021	15935
13156894	Umrangso	Umrangso	Dima Hasao District	Dima Hasao District	Assam	Assam	25.5119	92.7376	10376
13156858	Upar Hali	Upar Hali	Kamrup	Kamrup	Assam	Assam	26.1031	91.5088	7095
13156843	Uttar Athiabari	Uttar Athiabari	Barpeta	Barpeta	Assam	Assam	26.5233	90.9619	6091
13156855	Uttar Krishnapur Part-I	Uttar Krishnapur Part-I	Cachar	Cachar	Assam	Assam	24.7906	92.7934	6960
13156826	Uttar Krishnapur Pt III	Uttar Krishnapur Pt III	Cachar	Cachar	Assam	Assam	24.7759	92.7924	5187
1278895	Amarpur	Amarpur	Banka	Banka	Bihar	बिहार	25.0397	86.9025	25336
11725330	Amha	Amha	Supaul	Supaul	Bihar	बिहार	26.0518	86.6906	10396
10880228	Angar	Angar	Samastipur	Samastipur	Bihar	बिहार	25.8055	85.9072	6955
10509681	Anwari	Anwari	Kaimur District	Kaimur District	Bihar	बिहार	25.1532	83.6230	6702
10832437	Arak	Arak	Buxar	Buxar	Bihar	बिहार	25.6116	84.2216	6147
1278446	Araria	अररिया	Araria	Araria	Bihar	बिहार	26.1493	87.5132	79021
8740819	Areraj	Areraj	Purba Champaran	Purba Champaran	Bihar	बिहार	26.5503	84.6801	26014
1278483	Arrah	आरा	Bhojpur	Bhojpur	Bihar	बिहार	25.5563	84.6633	261430
1278334	Arwal	Arwal	Arwal	Arwal	Bihar	बिहार	25.2428	84.6657	51849
1278308	Asarganj	असरगंज	Munger	Munger	Bihar	बिहार	25.1505	86.6864	6327
1278148	Aurangabad	Aurangabad	Aurangabad	Aurangabad	Bihar	बिहार	24.7520	84.3742	102244
1277939	Bagaha	Bagaha	Pashchim Champaran	Pashchim Champaran	Bihar	बिहार	27.0992	84.0900	112634
1277940	Bagaha	Bagaha	Gaya	Gaya	Bihar	बिहार	24.5290	85.0602	91383
1277836	Bahadurganj	Bahadurganj	Kishanganj	Kishanganj	Bihar	बिहार	26.2617	87.8244	36993
1277748	Bairagnia	Bairagnia	Sitamarhi	Sitamarhi	Bihar	बिहार	26.7406	85.2732	42895
11725296	Bairo	Bairo	Supaul	Supaul	Bihar	बिहार	26.0144	86.5100	12258
1277688	Bakhri	Bakhri	Begusarai	Begusarai	Bihar	बिहार	25.5989	86.2607	40043
7626561	Bakhtiarpur	Bakhtiarpur	Patna	Patna	Bihar	बिहार	25.4560	85.5329	47897
1277684	Bakhtiyarpur	Bakhtiyarpur	Patna	Patna	Bihar	बिहार	25.4618	85.5318	34533
10880123	Balari urf Jagdishpur Deal	Balari urf Jagdishpur Deal	Samastipur	Samastipur	Bihar	बिहार	25.8123	85.8075	9957
11725288	Balha	Balha	Supaul	Supaul	Bihar	बिहार	26.0453	86.5446	5228
1277552	Ballia	Ballia	Begusarai	Begusarai	Bihar	बिहार	25.4214	86.3144	47550
1277322	Bangaon	Bangaon	Saharsa	Saharsa	Bihar	बिहार	25.8673	86.5115	60000
1277289	Banka	Banka	Banka	Banka	Bihar	बिहार	24.8809	86.9226	45977
1277263	Banmankhi	Banmankhi	Purnia	Purnia	Bihar	बिहार	25.8886	87.1942	26806
13156930	Banmankhi Bazar	Banmankhi Bazar	Purnia	Purnia	Bihar	बिहार	25.8876	87.1936	30336
1277038	Bar Bigha	Bar Bigha	Sheikhpura	Sheikhpura	Bihar	बिहार	25.2186	85.7332	41758
8439091	Bara	Bara	Gaya	Gaya	Bihar	बिहार	24.8058	84.7899	5185
1277053	Barauli	Barauli	Gopalganj	Gopalganj	Bihar	बिहार	26.3811	84.5865	41877
11184261	Barauni	Barauni	Begusarai	Begusarai	Bihar	बिहार	25.4709	85.9760	71660
9036524	Barbigha	Barbigha	Sheikhpura	Sheikhpura	Bihar	बिहार	25.2167	85.7333	46075
1276977	Barh	Barh	Patna	Patna	Bihar	बिहार	25.4834	85.7093	61470
1276954	Barhiya	Barhiya	Lakhisarai	Lakhisarai	Bihar	बिहार	25.2881	86.0206	43045
1276945	Bariarpur	Bariarpur	Munger	Munger	Bihar	बिहार	25.2879	86.5764	14595
1276837	Baruari	Baruari	Supaul	Supaul	Bihar	बिहार	26.0305	86.5965	11160
1276829	Baruni	Baruni	Begusarai	Begusarai	Bihar	बिहार	25.4751	85.9681	84888
11725247	Baspiti	Baspiti	Supaul	Supaul	Bihar	बिहार	26.0939	86.5289	10686
1276609	Begusarai	बेगुसराई	Begusarai	Begusarai	Bihar	बिहार	25.4185	86.1339	252008
10837461	Bela	Bela	Bhojpur	Bhojpur	Bihar	बिहार	25.5571	84.4308	26707
10880535	Bela Megh	Bela Megh	Samastipur	Samastipur	Bihar	बिहार	25.7111	85.7742	6540
1276495	Belsand	बेलसंड	Sitamarhi	Sitamarhi	Bihar	बिहार	26.4437	85.4008	20566
10400284	Benipur	Benipur	Darbhanga	Darbhanga	Bihar	बिहार	26.0551	86.1456	75317
1276393	Bettiah	बेतिया	Pashchim Champaran	Pashchim Champaran	Bihar	बिहार	26.8023	84.5031	132209
1276371	Bhabhua	Bhabhua	Kaimur District	Kaimur District	Bihar	बिहार	25.0405	83.6075	50179
1276300	Bhagalpur	Bhagalpur	Bhagalpur	Bhagalpur	Bihar	बिहार	25.2445	86.9718	400146
10880064	Bhagirathpur	Bhagirathpur	Samastipur	Samastipur	Bihar	बिहार	25.8937	85.7763	5323
10880230	Bhagwanpur Desua	Bhagwanpur Desua	Samastipur	Samastipur	Bihar	बिहार	25.8124	85.8382	10950
10880154	Bhagwanpur Kamla	Bhagwanpur Kamla	Samastipur	Samastipur	Bihar	बिहार	25.7710	85.7834	5895
10566406	Bhardua	Bhardua	Rohtas	Rohtas	Bihar	बिहार	24.9200	83.7948	5317
7626554	Bhawanipur	Bhawanipur	Supaul	Supaul	Bihar	बिहार	26.4535	87.0274	27000
10880113	Bhuindhara	Bhuindhara	Samastipur	Samastipur	Bihar	बिहार	25.8525	85.7605	6614
1275716	Bihar Sharif	Bihar Sharif	Nalanda	Nalanda	Bihar	बिहार	25.2008	85.5239	297268
1275719	Bihariganj	Bihariganj	Madhepura	Madhepura	Bihar	बिहार	25.7341	86.9884	32805
10894229	Bihat	Bihat	Begusarai	Begusarai	Bihar	बिहार	25.4253	86.0208	67952
1275712	Bihta	Bihta	Patna	Patna	Bihar	बिहार	25.5588	84.8714	47549
1275656	Bikram	Bikram	Patna	Patna	Bihar	बिहार	25.4471	84.8626	22486
1275655	Bikramganj	Bikramganj	Rohtas	Rohtas	Bihar	बिहार	25.2107	84.2551	48465
11725221	Bina	Bina	Supaul	Supaul	Bihar	बिहार	26.0792	86.6326	15633
1275499	Birpur	Birpur	Supaul	Supaul	Bihar	बिहार	26.5082	87.0119	19932
10880268	Bishunpur Hakimabad	Bishunpur Hakimabad	Samastipur	Samastipur	Bihar	बिहार	25.8453	85.8432	9653
1275389	Bodh Gaya	बोद्ध गया	Gaya	Gaya	Bihar	बिहार	24.6981	84.9869	38439
1275019	Buxar	Buxar	Buxar	Buxar	Bihar	बिहार	25.5755	83.9804	102861
11725210	Chain Singh Patti	Chain Singh Patti	Supaul	Supaul	Bihar	बिहार	26.1499	86.6211	8045
10880198	Chaita	Chaita	Samastipur	Samastipur	Bihar	बिहार	25.7671	85.8792	17613
10880082	Chak Nur	Chak Nur	Samastipur	Samastipur	Bihar	बिहार	25.8736	85.7602	5238
1274916	Chakai	Chakai	Jamui	Jamui	Bihar	बिहार	24.5493	86.3978	11525
1274899	Chakia	Chakia	Purba Champaran	Purba Champaran	Bihar	बिहार	26.4160	85.0466	20686
1274809	Chanari	Chanari	Rohtas	Rohtas	Bihar	बिहार	24.9156	83.7968	6569
10880526	Chand Chaur	Chand Chaur	Samastipur	Samastipur	Bihar	बिहार	25.7276	85.7865	33457
12503489	Chanpatia	Chanpatia	Pashchim Champaran	Pashchim Champaran	Bihar	बिहार	26.9444	84.5377	27095
1274353	Chapra	चप्रा	Saran	Saran	Bihar	बिहार	25.7803	84.7471	202352
1274342	Chhatapur	Chhatapur	Supaul	Supaul	Bihar	बिहार	26.2197	87.0048	23425
1273856	Colgong	Colgong	Bhagalpur	Bhagalpur	Bihar	बिहार	25.2633	87.2326	33700
1273628	Dalsingh Sarai	Dalsingh Sarai	Samastipur	Samastipur	Bihar	बिहार	25.6680	85.8364	23862
13156926	Damodarpur	Damodarpur	Muzaffarpur	Muzaffarpur	Bihar	बिहार	26.1397	85.3509	13884
1273491	Darbhanga	दरभंगा	Darbhanga	Darbhanga	Bihar	बिहार	26.1522	85.8971	296039
1273390	Daudnagar	Daudnagar	Aurangabad	Aurangabad	Bihar	बिहार	25.0347	84.4009	52364
1273043	Dhaka	Dhaka	Purba Champaran	Purba Champaran	Bihar	बिहार	26.6748	85.1670	42063
10880081	Dharampur	Dharampur	Samastipur	Samastipur	Bihar	बिहार	25.8755	85.7686	5291
1272610	Dighwara	Dighwara	Saran	Saran	Bihar	बिहार	25.7443	85.0100	32741
1273581	Dinapore	Dinapore	Patna	Patna	Bihar	बिहार	25.6370	85.0479	152940
13156929	Dinapur Cantonment	Dinapur Cantonment	Patna	Patna	Bihar	बिहार	25.6362	85.0203	28723
13156932	Dinapur Nizamat	Dinapur Nizamat	Patna	Patna	Bihar	बिहार	25.6385	85.0512	182429
13156918	Dumari urf Damodarpur Shahjahan	Dumari urf Damodarpur Shahjahan	Muzaffarpur	Muzaffarpur	Bihar	बिहार	26.1048	85.3577	6301
1272229	Dumra	डुमरा	Sitamarhi	Sitamarhi	Bihar	बिहार	26.5671	85.5204	15778
1272225	Dumraon	डुमराँव	Buxar	Buxar	Bihar	बिहार	25.5526	84.1515	53618
1272099	Ekangar Sarai	Ekangar Sarai	Nalanda	Nalanda	Bihar	बिहार	25.2234	85.2298	6672
11725311	Ekma	Ekma	Supaul	Supaul	Bihar	बिहार	26.0541	86.6121	10072
1271913	Fatehpur	फ़तेहपुर	Patna	Patna	Bihar	बिहार	25.5089	85.1939	11982
1271892	Fatwa	Fatwa	Patna	Patna	Bihar	बिहार	25.5096	85.3050	50961
1271874	Forbesganj	Forbesganj	Araria	Araria	Bihar	बिहार	26.3025	87.2656	50475
1271439	Gaya	Gaya	Gaya	Gaya	Bihar	बिहार	24.7969	85.0038	474093
10905380	Ghazipur	Ghazipur	Munger	Munger	Bihar	बिहार	25.0983	86.6603	11299
1271286	Ghogardiha	Ghogardiha	Madhubani	Madhubani	Bihar	बिहार	26.2799	86.4700	18257
1269373	Gogri Jamalpur	Gogri Jamalpur	Khagaria	Khagaria	Bihar	बिहार	25.4112	86.6593	37753
1270965	Gopalganj	Gopalganj	Gopalganj	Gopalganj	Bihar	बिहार	26.4673	84.4404	67339
13156925	Habibpur	Habibpur	Bhagalpur	Bhagalpur	Bihar	बिहार	25.2383	86.9468	12063
1270525	Hajipur	Hajipur	Vaishali	Vaishali	Bihar	बिहार	25.6854	85.2098	147688
1270412	Hanspura	Hanspura	Aurangabad	Aurangabad	Bihar	बिहार	25.0572	84.5490	7940
11725334	Hardi	Hardi	Supaul	Supaul	Bihar	बिहार	26.0785	86.6809	20287
10820096	Hat Saraiya	Hat Saraiya	Pashchim Champaran	Pashchim Champaran	Bihar	बिहार	26.7946	84.4853	6863
1270212	Hathwa	Hathwa	Gopalganj	Gopalganj	Bihar	बिहार	26.3554	84.2976	7156
1270102	Hilsa	Hilsa	Nalanda	Nalanda	Bihar	बिहार	25.3164	85.2823	51052
1270021	Hisua	हिसुआ	Nawada	Nawada	Bihar	बिहार	24.8336	85.4173	32585
1269666	Islampur	Islampur	Nalanda	Nalanda	Bihar	बिहार	25.1408	85.2059	35641
1269573	Jagdispur	Jagdispur	Bhojpur	Bhojpur	Bihar	बिहार	25.4681	84.4194	32447
1269557	Jahanabad	Jahanabad	Jehanabad	Jehanabad	Bihar	बिहार	25.2137	84.9871	103202
1269093	Jainagar	जयनगर	Madhubani	Madhubani	Bihar	बिहार	26.5905	86.1379	21782
1269442	Jalalgarh	Jalalgarh	Purnia	Purnia	Bihar	बिहार	25.9572	87.5302	7585
1269374	Jamalpur	Jamalpur	Munger	Munger	Bihar	बिहार	25.3126	86.4889	105434
1269291	Jamui	Jamui	Jamui	Jamui	Bihar	बिहार	24.9261	86.2253	87357
10832916	Janpur	Janpur	Patna	Patna	Bihar	बिहार	25.2958	84.8789	10614
1269046	Jhajha	झाझा	Jamui	Jamui	Bihar	बिहार	24.7711	86.3789	40646
1269012	Jhanjharpur	Jhanjharpur	Madhubani	Madhubani	Bihar	बिहार	26.2647	86.2799	31283
10880105	Jitwarpur Chauth	Jitwarpur Chauth	Samastipur	Samastipur	Bihar	बिहार	25.8499	85.8074	9267
10880104	Jitwarpur Nizamat	Jitwarpur Nizamat	Samastipur	Samastipur	Bihar	बिहार	25.8489	85.8006	10568
1268855	Jogbani	Jogbani	Araria	Araria	Bihar	बिहार	26.3990	87.2652	39281
1268752	Kab	Kab	Patna	Patna	Bihar	बिहार	25.3892	84.7895	10141
1267976	Kantai	Kantai	Muzaffarpur	Muzaffarpur	Bihar	बिहार	26.2142	85.2975	25051
10821819	Kargahia Purab	Kargahia Purab	Pashchim Champaran	Pashchim Champaran	Bihar	बिहार	26.7887	84.5298	9995
11725202	Kariho	Kariho	Supaul	Supaul	Bihar	बिहार	26.1212	86.6494	12306
1259108	Kasba	Kasba	Purnia	Purnia	Bihar	बिहार	25.8564	87.5384	30421
13156928	Kataiya	Kataiya	Gopalganj	Gopalganj	Bihar	बिहार	26.5681	84.0833	20193
1267480	Katihar	Katihar	Katihar	Katihar	Bihar	बिहार	25.5385	87.5704	240838
1267231	Kesariya	Kesariya	Purba Champaran	Purba Champaran	Bihar	बिहार	26.3499	84.8709	18984
13715447	Kewas Nizamat	Kewas Nizamat	Samastipur	Samastipur	Bihar	बिहार	25.8263	85.8610	6599
1267189	Khagaria	Khagaria	Khagaria	Khagaria	Bihar	बिहार	25.5022	86.4671	49982
1267187	Khagaul	खगौल	Patna	Patna	Bihar	बिहार	25.5790	85.0456	51577""",
        """1266975	Kharagpur	खडगपुर	Munger	Munger	Bihar	बिहार	25.1245	86.5558	31385
1266598	Khusropur	Khusropur	Patna	Patna	Bihar	बिहार	25.4817	85.3849	15731
1266489	Kishanganj	Kishanganj	Kishanganj	Kishanganj	Bihar	बिहार	26.1022	87.9553	105782
1266448	Koath	Koath	Rohtas	Rohtas	Bihar	बिहार	25.3264	84.2598	18890
1266372	Koelwar	Koelwar	Bhojpur	Bhojpur	Bihar	बिहार	25.5805	84.7975	25494
11011476	Kurthaur	Kurthaur	Patna	Patna	Bihar	बिहार	25.5620	85.1217	9880
13715448	Lakhmipur Maheshpatti Deal	Lakhmipur Maheshpatti Deal	Samastipur	Samastipur	Bihar	बिहार	25.7969	85.7990	12015
1265170	Lalganj	Lalganj	Vaishali	Vaishali	Bihar	बिहार	25.8689	85.1739	37098
10894326	Laruara	Laruara	Begusarai	Begusarai	Bihar	बिहार	25.4540	86.1212	9376
10980659	Lau	Lau	Gaya	Gaya	Bihar	बिहार	24.9464	84.8756	5933
11725318	Laukaha	Laukaha	Supaul	Supaul	Bihar	बिहार	26.0336	86.6471	10689
1264735	Luckeesarai	Luckeesarai	Lakhisarai	Lakhisarai	Bihar	बिहार	25.1765	86.0947	99979
1264570	Madhepura	मधेपुरा	Madhepura	Madhepura	Bihar	बिहार	25.9213	86.7927	54472
1264557	Madhuban	Madhuban	Purba Champaran	Purba Champaran	Bihar	बिहार	26.4386	85.1357	17510
1264555	Madhubani	Madhubani	Madhubani	Madhubani	Bihar	बिहार	26.3537	86.0717	75736
10834495	Madhurampur Dehri	Madhurampur Dehri	Rohtas	Rohtas	Bihar	बिहार	24.9690	84.1964	137231
1264436	Maharajgani	Maharajgani	Siwan	Siwan	Bihar	बिहार	26.1102	84.5036	24282
10400295	Mahnar Bazar	Mahnar Bazar	Vaishali	Vaishali	Bihar	बिहार	25.6096	85.4808	48293
11011771	Mahuli	Mahuli	Patna	Patna	Bihar	बिहार	25.5430	85.2268	5881
1264282	Mairwa	Mairwa	Siwan	Siwan	Bihar	बिहार	26.2322	84.1635	23565
13156919	Majhauli Khetal	Majhauli Khetal	Muzaffarpur	Muzaffarpur	Bihar	बिहार	26.1102	85.3664	6820
10834074	Makhdumpur	Makhdumpur	Jehanabad	Jehanabad	Bihar	बिहार	25.0657	84.9725	31994
10894231	Malhipur	Malhipur	Begusarai	Begusarai	Bihar	बिहार	25.4069	86.0234	12439
1263807	Maner	मनेर	Patna	Patna	Bihar	बिहार	25.6460	84.8729	40068
1263723	Manihari	Manihari	Katihar	Katihar	Bihar	बिहार	25.3389	87.6200	26629
10880794	Mansur Chak	Mansur Chak	Begusarai	Begusarai	Bihar	बिहार	25.6231	85.9208	5359
1263528	Marhaura	मढ़ौरा	Saran	Saran	Bihar	बिहार	25.9735	84.8680	29932
1263427	Masaurhi Buzurg	Masaurhi Buzurg	Patna	Patna	Bihar	बिहार	25.3542	85.0319	59803
10880091	Mathurapur	Mathurapur	Samastipur	Samastipur	Bihar	बिहार	25.8710	85.7882	7627
10880736	Mehsari	Mehsari	Samastipur	Samastipur	Bihar	बिहार	25.7334	85.8496	11588
1263181	Mehsi	Mehsi	Purba Champaran	Purba Champaran	Bihar	बिहार	26.3557	85.0925	25995
11011602	Mirchi	Mirchi	Patna	Patna	Bihar	बिहार	25.5554	85.2139	5938
8439149	Mirganj	Mirganj	Gopalganj	Gopalganj	Bihar	बिहार	26.3734	84.3349	26240
13156915	Mohanpur	Mohanpur	Sitamarhi	Sitamarhi	Bihar	बिहार	26.6053	85.5179	5815
1262884	Mohiuddinnagar	Mohiuddinnagar	Samastipur	Samastipur	Bihar	बिहार	25.5737	85.6694	14938
1262852	Mokameh	Mokameh	Patna	Patna	Bihar	बिहार	25.3966	85.9219	60678
1262710	Mothihari	मोतिहारी	Purba Champaran	Purba Champaran	Bihar	बिहार	26.6486	84.9166	126158
12519055	Motipur	Motipur	Muzaffarpur	Muzaffarpur	Bihar	बिहार	26.2527	85.1608	28572
1262482	Munger	Munger	Munger	Munger	Bihar	बिहार	25.3746	86.4745	213303
10880236	Muriaro	Muriaro	Samastipur	Samastipur	Bihar	बिहार	25.8205	85.9029	5457
1262419	Murliganj	Murliganj	Madhepura	Madhepura	Bihar	बिहार	25.8969	86.9958	28691
1262330	Muzaffarpur	मुजफ्फरपुर	Muzaffarpur	Muzaffarpur	Bihar	बिहार	26.1226	85.3906	354462
1262318	Nabinagar	Nabinagar	Aurangabad	Aurangabad	Bihar	बिहार	24.6068	84.1262	23984
1261784	Narkatiaganj	Narkatiaganj	Pashchim Champaran	Pashchim Champaran	Bihar	बिहार	27.1038	84.4618	49507
1261722	Nasriganj	Nasriganj	Rohtas	Rohtas	Bihar	बिहार	25.0514	84.3284	23819
1261699	Naubatpur	Naubatpur	Patna	Patna	Bihar	बिहार	25.4986	84.9608	25011
1261696	Naugachhia	Naugachhia	Bhagalpur	Bhagalpur	Bihar	बिहार	25.3881	87.0991	49069
1261631	Nawada	Nawada	Nawada	Nawada	Bihar	बिहार	24.8867	85.5436	98029
1261285	Nirmali	Nirmali	Supaul	Supaul	Bihar	बिहार	26.3140	86.5854	20189
11011454	Nohsa	Nohsa	Patna	Patna	Bihar	बिहार	25.5653	85.0560	16680
10836504	Nokha	Nokha	Rohtas	Rohtas	Bihar	बिहार	25.1048	84.1162	27302
10894224	Nurpur	Nurpur	Begusarai	Begusarai	Bihar	बिहार	25.4241	86.0435	7202
1261085	Obra	Obra	Aurangabad	Aurangabad	Bihar	बिहार	24.8910	84.3742	14786
13156921	Padri	Padri	Darbhanga	Darbhanga	Bihar	बिहार	26.1645	85.9124	7566
12519043	Pakridayal	Pakridayal	Purba Champaran	Purba Champaran	Bihar	बिहार	26.5627	85.0452	29582
10812896	Pareo	Pareo	Patna	Patna	Bihar	बिहार	25.5582	84.8017	8435
10880152	Pataili	Pataili	Samastipur	Samastipur	Bihar	बिहार	25.7872	85.8316	12285
1260086	Patna	पटना	Patna	Patna	Bihar	बिहार	25.5941	85.1356	1684297
13156931	Phulwari Sharif	Phulwari Sharif	Patna	Patna	Bihar	बिहार	25.5776	85.0725	81740
1259530	Piro	Piro	Bhojpur	Bhojpur	Bihar	बिहार	25.3322	84.4045	33785
11027766	Punadih	Punadih	Patna	Patna	Bihar	बिहार	25.5484	85.2649	8277
1259210	Pupri	Pupri	Sitamarhi	Sitamarhi	Bihar	बिहार	26.4708	85.7031	15129
1259202	Puraini	Puraini	Bhagalpur	Bhagalpur	Bihar	बिहार	25.1426	86.9797	30829
1259166	Purnia	पुर्णिया	Purnia	Purnia	Bihar	बिहार	25.7789	87.4742	282248
1259060	Rafiganj	Rafiganj	Aurangabad	Aurangabad	Bihar	बिहार	24.8176	84.6345	35536
1259047	Raghunathpur	Raghunathpur	Katihar	Katihar	Bihar	बिहार	25.6449	87.9176	6355
1258895	Rajauli	Rajauli	Nawada	Nawada	Bihar	बिहार	24.6449	85.5003	30170
1258864	Rajgir	Rajgir	Nalanda	Nalanda	Bihar	बिहार	25.0283	85.4208	41587
13156927	Rajopatti urf Kota Bazar	Rajopatti urf Kota Bazar	Sitamarhi	Sitamarhi	Bihar	बिहार	26.5841	85.5051	14631
1258682	Ramgarh	Ramgarh	Kaimur District	Kaimur District	Bihar	बिहार	25.2889	83.6535	8690
1258639	Ramnagar	Ramnagar	Pashchim Champaran	Pashchim Champaran	Bihar	बिहार	27.1637	84.3234	48411
1258294	Raxaul	रक्सौल	Purba Champaran	Purba Champaran	Bihar	बिहार	26.9798	84.8507	55536
1258186	Revelganj	Revelganj	Saran	Saran	Bihar	बिहार	25.7898	84.6360	39039
10400291	Rosera	Rosera	Samastipur	Samastipur	Bihar	बिहार	25.7549	86.0315	31155
1257936	Rusera	Rusera	Samastipur	Samastipur	Bihar	बिहार	25.7536	86.0260	28781
11027750	Sabalpur	Sabalpur	Patna	Patna	Bihar	बिहार	25.5609	85.2703	19183
1257918	Sabaur	Sabaur	Bhagalpur	Bhagalpur	Bihar	बिहार	25.2428	87.0447	12575
1257830	Sagauli	Sagauli	Purba Champaran	Purba Champaran	Bihar	बिहार	26.7639	84.7434	38815
1257804	Saharsa	सहरसा	Saharsa	Saharsa	Bihar	बिहार	25.8750	86.5961	156540
1257793	Sahibganj	Sahibganj	Muzaffarpur	Muzaffarpur	Bihar	बिहार	26.3083	84.9270	23224
13156920	Saidpura	Saidpura	Patna	Patna	Bihar	बिहार	25.5768	85.0454	7392
1257551	Samastipur	Samastipur	Samastipur	Samastipur	Bihar	बिहार	25.8622	85.7795	67925
10812086	Sanrha	Sanrha	Saran	Saran	Bihar	बिहार	25.7979	84.7505	11362
10834311	Saraiya	Saraiya	Rohtas	Rohtas	Bihar	बिहार	24.8012	84.0816	8260
13156923	Sarimpur	Sarimpur	Buxar	Buxar	Bihar	बिहार	25.5877	83.9933	8020
1257086	Sasaram	Sasaram	Rohtas	Rohtas	Bihar	बिहार	24.9494	84.0165	147408
10886277	Satghara	Satghara	Madhubani	Madhubani	Bihar	बिहार	26.3977	86.1678	8060
9794300	Shahbazpur	शाहबाजपुर	Araria	Araria	Bihar	बिहार	26.3051	87.2887	38000
1256715	Shahpur	Shahpur	Bhojpur	Bhojpur	Bihar	बिहार	25.6029	84.4041	17767
1256698	Sheikhpura	Sheikhpura	Sheikhpura	Sheikhpura	Bihar	बिहार	25.1399	85.8410	62927
13156924	Shekhpura	Shekhpura	Muzaffarpur	Muzaffarpur	Bihar	बिहार	26.1439	85.3907	10204
1256597	Sheohar	Sheohar	Sheohar	Sheohar	Bihar	बिहार	26.5139	85.2934	28116
1256572	Sherghati	Sherghati	Gaya	Gaya	Bihar	बिहार	24.5595	84.7916	40666
1256467	Shitab Diara	Shitab Diara	Saran	Saran	Bihar	बिहार	25.7563	84.6133	11800
1256295	Silao	Silao	Nalanda	Nalanda	Bihar	बिहार	25.0836	85.4280	25674
13156913	Singhesar Asthan	Singhesar Asthan	Madhepura	Madhepura	Bihar	बिहार	25.9825	86.7945	5298
1255983	Sitamarhi	Sitamarhi	Sitamarhi	Sitamarhi	Bihar	बिहार	26.5936	85.4906	67818
1255927	Siwan	Siwan	Siwan	Siwan	Bihar	बिहार	26.2210	84.3561	135066
10400293	Sonepur	Sonepur	Saran	Saran	Bihar	बिहार	25.6961	85.1667	37776
1255540	Sukhpur Solhani	Sukhpur Solhani	Supaul	Supaul	Bihar	बिहार	26.0640	86.5436	10281
8439888	Sultanganj	Sultanganj	Bhagalpur	Bhagalpur	Bihar	बिहार	25.2383	86.7356	52892
1255396	Supaul	Supaul	Supaul	Supaul	Bihar	बिहार	26.1153	86.5951	65437
10880231	Supaul	Supaul	Samastipur	Samastipur	Bihar	बिहार	25.8253	85.8514	6407
13156922	Talkhapur Dumra	Talkhapur Dumra	Sitamarhi	Sitamarhi	Bihar	बिहार	26.5615	85.5074	7970
10837742	Tar	Tar	Bhojpur	Bhojpur	Bihar	बिहार	25.3959	84.3433	6123
1254899	Tarapur	Tarapur	Munger	Munger	Bihar	बिहार	25.0907	86.6620	7450
1254813	Teghra	Teghra	Begusarai	Begusarai	Bihar	बिहार	25.4904	85.9400	56234
1254797	Tekari	Tekari	Gaya	Gaya	Bihar	बिहार	24.9425	84.8427	21324
11725250	Telwa	Telwa	Supaul	Supaul	Bihar	बिहार	26.0877	86.5170	10269
1254694	Thakurganj	Thakurganj	Kishanganj	Kishanganj	Bihar	बिहार	26.4274	88.1311	18348
13156914	Tola Baliadih	Tola Baliadih	Jamui	Jamui	Bihar	बिहार	24.7372	86.4334	5400
13156917	Tola Chain	Tola Chain	Jamui	Jamui	Bihar	बिहार	24.7408	86.4065	6072
10821816	Tola Mansaraut	Tola Mansaraut	Pashchim Champaran	Pashchim Champaran	Bihar	बिहार	26.8013	84.5391	6451
13156916	Tola Pairamatihana	Tola Pairamatihana	Jamui	Jamui	Bihar	बिहार	24.6759	86.3474	5858
10821761	Tola Rampurwa Motalke Kurwa Mathia	Tola Rampurwa Motalke Kurwa Mathia	Pashchim Champaran	Pashchim Champaran	Bihar	बिहार	26.8659	84.5279	13758
1252930	Waris Aliganj	Waris Aliganj	Nawada	Nawada	Bihar	बिहार	25.0172	85.6405	35243
13156934	Behlana	Behlana	Chandigarh	Chandigarh	Chandigarh	Chandigarh	30.6781	76.8006	8281
1274746	Chandigarh	चंडीगढ़	Chandigarh	Chandigarh	Chandigarh	Chandigarh	30.7363	76.7884	970602
6989785	Dariya	Dariya	Chandigarh	Chandigarh	Chandigarh	Chandigarh	30.6986	76.8176	14470
13156933	Khuda Alisher	Khuda Alisher	Chandigarh	Chandigarh	Chandigarh	Chandigarh	30.7747	76.8118	6831
13156935	Mauli Jagran	Mauli Jagran	Chandigarh	Chandigarh	Chandigarh	Chandigarh	30.6919	76.8259	10786
13156943	Aamadi	Aamadi	Dhamtari	Dhamtari	Chhattisgarh	Chhattisgarh	20.7710	81.4899	6600
1279409	Abhanpur	अभनपुर	Raipur	Raipur	Chhattisgarh	Chhattisgarh	21.0531	81.7409	14432
1279357	Adbhar	Adbhar	Sakti	Sakti	Chhattisgarh	Chhattisgarh	21.9535	83.0247	7272
10447536	Ahiwara	Ahiwara	Durg	Durg	Chhattisgarh	Chhattisgarh	21.3580	81.4179	20384
1279144	Akaltara	अकलतरा	Janjgir-Champa	Janjgir-Champa	Chhattisgarh	Chhattisgarh	22.0246	82.4264	22712
1278869	Ambagarh Chauki	Ambagarh Chauki	Mohla Manpur Ambagarh Chouki	Mohla Manpur Ambagarh Chouki	Chhattisgarh	Chhattisgarh	20.7764	80.7461	9889
1278827	Ambikapur	Ambikapur	Surguja	Surguja	Chhattisgarh	Chhattisgarh	23.1189	83.1954	121071
1278530	Antagarh	Antagarh	Uttar Bastar Kanker	Uttar Bastar Kanker	Chhattisgarh	Chhattisgarh	20.0926	81.1586	6777
1278458	Arang	आरंग	Raipur	Raipur	Chhattisgarh	Chhattisgarh	21.1964	81.9691	19091
10781410	Bacheli	Bacheli	Dakshin Bastar Dantewada	Dakshin Bastar Dantewada	Chhattisgarh	Chhattisgarh	18.6843	81.2686	21435
1277918	Bagbahra	Bagbahra	Mahasamund	Mahasamund	Chhattisgarh	Chhattisgarh	21.0461	82.3864	19529
1277875	Bagicha	Bagicha	Jashpur	Jashpur	Chhattisgarh	Chhattisgarh	22.9773	83.6570	10427
1277769	Baikunthpur	Baikunthpur	Koriya	Koriya	Chhattisgarh	Chhattisgarh	23.2621	82.5605	28431
1277535	Balod	Balod	Balod	Balod	Chhattisgarh	Chhattisgarh	20.7308	81.2058	23648
1277533	Baloda	Baloda	Janjgir-Champa	Janjgir-Champa	Chhattisgarh	Chhattisgarh	22.1389	82.4817	13630
1277530	Baloda Bazar	Baloda Bazar	Baloda Bazar	Baloda Bazar	Chhattisgarh	Chhattisgarh	21.6568	82.1606	26632
1277088	Baramkela	Baramkela	Sarangarh Bilaigarh	Sarangarh Bilaigarh	Chhattisgarh	Chhattisgarh	21.5649	83.2611	5600
1276847	Barsur	Barsur	Dakshin Bastar Dantewada	Dakshin Bastar Dantewada	Chhattisgarh	Chhattisgarh	19.1356	81.3839	6636
1276756	Basna	बसना	Mahasamund	Mahasamund	Chhattisgarh	Chhattisgarh	21.2788	82.8267	10345
1276738	Bastar	Bastar	Bastar	Bastar	Chhattisgarh	Chhattisgarh	19.2031	81.9296	10048
1276478	Bemetara	Bemetara	Bemetara	Bemetara	Chhattisgarh	Chhattisgarh	21.7156	81.5342	28536
1276433	Berla	Berla	Bemetara	Bemetara	Chhattisgarh	Chhattisgarh	21.5258	81.4784	5165
1276258	Bhairamgarh	Bhairamgarh	Bijapur	Bijapur	Chhattisgarh	Chhattisgarh	19.0064	81.0592	9026
1276242	Bhakhara	Bhakhara	Dhamtari	Dhamtari	Chhattisgarh	Chhattisgarh	20.8995	81.6028	7547
1276151	Bhanpuri	Bhanpuri	Raj Nandgaon	Raj Nandgaon	Chhattisgarh	Chhattisgarh	21.0919	80.9322	17270
1333553	Bhanupratappur	Bhanupratappur	Uttar Bastar Kanker	Uttar Bastar Kanker	Chhattisgarh	Chhattisgarh	20.3098	81.0731	8125
1276084	Bhatapara	Bhatapara	Baloda Bazar	Baloda Bazar	Chhattisgarh	Chhattisgarh	21.7350	81.9471	57537
1276079	Bhatgaon	भटगाँव	Raipur	Raipur	Chhattisgarh	Chhattisgarh	21.1500	81.7000	8044
13156954	Bhatgaon	Bhatgaon	Surajpur	Surajpur	Chhattisgarh	Chhattisgarh	23.3598	82.9966	11204""",
        """1276003	Bhelai	Bhelai	Korba	Korba	Chhattisgarh	Chhattisgarh	22.3093	82.6095	27158
1275971	Bhilai	भिलाई	Durg	Durg	Chhattisgarh	Chhattisgarh	21.2092	81.4285	627734
13156961	Bhilai Charoda	Bhilai Charoda	Durg	Durg	Chhattisgarh	Chhattisgarh	21.2231	81.4561	98008
1275700	Bijapur	Bijapur	Bijapur	Bijapur	Chhattisgarh	Chhattisgarh	18.7939	80.8160	16129
1275649	Bilaigarh	Bilaigarh	Sarangarh Bilaigarh	Sarangarh Bilaigarh	Chhattisgarh	Chhattisgarh	21.6381	82.7235	5544
1275637	Bilaspur	Bilaspur	Bilaspur	Bilaspur	Chhattisgarh	Chhattisgarh	22.0800	82.1554	365579
8858031	Bilha	Bilha	Bilaspur	Bilaspur	Chhattisgarh	Chhattisgarh	21.9500	82.0500	11048
10244618	Bishrampur	Bishrampur	Surajpur	Surajpur	Chhattisgarh	Chhattisgarh	23.1897	83.0047	11367
10704815	Bodri	Bodri	Bilaspur	Bilaspur	Chhattisgarh	Chhattisgarh	22.0235	82.1136	17481
1275254	Borigumma	बोरिगुम्मा	Chhattisgarh	Chhattisgarh	Chhattisgarh	Chhattisgarh	19.0468	82.5532	9785
1275241	Borla	Borla	Kabeerdham	Kabeerdham	Chhattisgarh	Chhattisgarh	22.1640	81.2185	5689
1274837	Champa	Champa	Janjgir-Champa	Janjgir-Champa	Chhattisgarh	Chhattisgarh	22.0353	82.6423	45256
13156946	Chandrapur	Chandrapur	Sakti	Sakti	Chhattisgarh	Chhattisgarh	21.7076	83.2349	7688
1274600	Charama	Charama	Uttar Bastar Kanker	Uttar Bastar Kanker	Chhattisgarh	Chhattisgarh	20.4932	81.3675	9707
1274278	Chhuikhadan	Chhuikhadan	Khairgarh Chhuikhadan Gandai	Khairgarh Chhuikhadan Gandai	Chhattisgarh	Chhattisgarh	21.5232	80.9979	7093
1274277	Chhura	Chhura	Gariyaband	Gariyaband	Chhattisgarh	Chhattisgarh	20.8112	82.2091	6095
13156949	Chhurikala	Chhurikala	Korba	Korba	Chhattisgarh	Chhattisgarh	22.4814	82.6129	8239
10444783	Chikhlakasa	Chikhlakasa	Balod	Balod	Chhattisgarh	Chhattisgarh	20.6000	81.0778	6160
1273752	Dabra	Dabra	Sakti	Sakti	Chhattisgarh	Chhattisgarh	21.7804	83.0824	7854
1333526	Dalli Rajhara	Dalli Rajhara	Balod	Balod	Chhattisgarh	Chhattisgarh	20.5857	81.0750	44363
1273525	Dantewara	Dantewara	Dakshin Bastar Dantewada	Dakshin Bastar Dantewada	Chhattisgarh	Chhattisgarh	18.8888	81.3507	13633
13156941	Daundi Lohara	Daundi Lohara	Balod	Balod	Chhattisgarh	Chhattisgarh	20.7911	81.0556	6045
1273236	Deokar	Deokar	Bemetara	Bemetara	Chhattisgarh	Chhattisgarh	21.5667	81.3167	6358
1273201	Deori	Deori	Baloda Bazar	Baloda Bazar	Chhattisgarh	Chhattisgarh	21.4500	82.6167	12286
10705043	Deori	Deori	Bilaspur	Bilaspur	Chhattisgarh	Chhattisgarh	22.0990	82.2664	17265
1273024	Dhamda	Dhamda	Durg	Durg	Chhattisgarh	Chhattisgarh	21.4500	81.3167	9961
1272997	Dhamtari	Dhamtari	Dhamtari	Dhamtari	Chhattisgarh	Chhattisgarh	20.7072	81.5487	101677
8985840	Dharamjaigarh	Dharamjaigarh	Raigarh	Raigarh	Chhattisgarh	Chhattisgarh	22.4638	83.2113	14354
1272409	Dondi	Dondi	Balod	Balod	Chhattisgarh	Chhattisgarh	20.4881	81.0871	8042
1272400	Dongargaon	डोंगरगांव	Raj Nandgaon	Raj Nandgaon	Chhattisgarh	Chhattisgarh	20.9717	80.8508	14693
1272396	Dongargarh	डोंगरगड	Raj Nandgaon	Raj Nandgaon	Chhattisgarh	Chhattisgarh	21.1889	80.7546	37372
13156944	Dornapal	Dornapal	Sukma	Sukma	Chhattisgarh	Chhattisgarh	18.1551	81.5086	7238
13156940	Durena	Durena	Korba	Korba	Chhattisgarh	Chhattisgarh	22.3817	82.5863	5892
1272181	Durg	दुर्ग	Durg	Durg	Chhattisgarh	Chhattisgarh	21.1915	81.2762	268806
1271887	Fingeshwar	Fingeshwar	Gariyaband	Gariyaband	Chhattisgarh	Chhattisgarh	20.9690	82.0404	9752
1271734	Gandai	गंडई	Khairgarh Chhuikhadan Gandai	Khairgarh Chhuikhadan Gandai	Chhattisgarh	Chhattisgarh	21.6667	81.1001	13278
1271534	Gariaband	Gariaband	Gariyaband	Gariyaband	Chhattisgarh	Chhattisgarh	20.6332	82.0622	10517
1271464	Gaurela	Gaurela	Gaurella Pendra Marwahi	Gaurella Pendra Marwahi	Chhattisgarh	Chhattisgarh	22.7545	81.9011	18165
1271361	Gharghoda	घरघोड़ा	Raigarh	Raigarh	Chhattisgarh	Chhattisgarh	22.1743	83.3517	9455
1271215	Gidam	Gidam	Dakshin Bastar Dantewada	Dakshin Bastar Dantewada	Chhattisgarh	Chhattisgarh	18.9743	81.3989	7440
1270699	Gundardehi	Gundardehi	Balod	Balod	Chhattisgarh	Chhattisgarh	20.9462	81.2892	8614
1270030	Hirmi	Hirmi	Baloda Bazar	Baloda Bazar	Chhattisgarh	Chhattisgarh	21.5386	81.9403	5139
1269578	Jagdalpur	जगदलपुर	Bastar	Bastar	Chhattisgarh	Chhattisgarh	19.0814	82.0213	125463
13156947	Jaijepur	Jaijepur	Sakti	Sakti	Chhattisgarh	Chhattisgarh	21.8313	82.8164	7946
1269289	Jamul	Jamul	Durg	Durg	Chhattisgarh	Chhattisgarh	21.2500	81.4000	25878
1269239	Janjgir	Janjgir	Janjgir-Champa	Janjgir-Champa	Chhattisgarh	Chhattisgarh	22.0092	82.5778	32833
8446735	Jarhi	Jarhi	Surajpur	Surajpur	Chhattisgarh	Chhattisgarh	23.3592	83.0447	7228
1269177	Jashpur Nagar	Jashpur Nagar	Jashpur	Jashpur	Chhattisgarh	Chhattisgarh	22.8878	84.1386	28301
13156945	Jhagrakhand	Jhagrakhand	Manendragarh Chirimiri Bharatpur	Manendragarh Chirimiri Bharatpur	Chhattisgarh	Chhattisgarh	23.1942	82.1976	7680
1268772	Junagarh	Junagarh	Chhattisgarh	Chhattisgarh	Chhattisgarh	Chhattisgarh	19.8599	82.9339	19656
1268031	Kanker	Kanker	Uttar Bastar Kanker	Uttar Bastar Kanker	Chhattisgarh	Chhattisgarh	20.2719	81.4918	37442
1267593	Kasdol	Kasdol	Baloda Bazar	Baloda Bazar	Chhattisgarh	Chhattisgarh	21.6186	82.4249	14071
1267517	Katghora	कटघोरा	Korba	Korba	Chhattisgarh	Chhattisgarh	22.5025	82.5428	22690
1267369	Kawardha	Kawardha	Kabeerdham	Kabeerdham	Chhattisgarh	Chhattisgarh	22.0085	81.2315	46657
1267221	Keskal	Keskal	Kondagaon	Kondagaon	Chhattisgarh	Chhattisgarh	20.0836	81.5867	11115
1267174	Khairagarh	Khairagarh	Khairgarh Chhuikhadan Gandai	Khairgarh Chhuikhadan Gandai	Chhattisgarh	Chhattisgarh	21.4186	80.9794	22564
1267083	Khamharia	Khamharia	Mahasamund	Mahasamund	Chhattisgarh	Chhattisgarh	20.9760	82.2512	6998
1266882	Kharod	Kharod	Janjgir-Champa	Janjgir-Champa	Chhattisgarh	Chhattisgarh	21.7442	82.5788	10193
1266878	Kharora	Kharora	Raipur	Raipur	Chhattisgarh	Chhattisgarh	21.4010	81.9276	9236
1266872	Kharsia	Kharsia	Raigarh	Raigarh	Chhattisgarh	Chhattisgarh	21.9895	83.1048	18939
13156958	Khongapani	Khongapani	Manendragarh Chirimiri Bharatpur	Manendragarh Chirimiri Bharatpur	Chhattisgarh	Chhattisgarh	23.1912	82.1626	17400
8581647	Kirandul	Kirandul	Dakshin Bastar Dantewada	Dakshin Bastar Dantewada	Chhattisgarh	Chhattisgarh	18.6365	81.2583	19053
13156957	Kirodimalnagar	Kirodimalnagar	Raigarh	Raigarh	Chhattisgarh	Chhattisgarh	21.9269	83.3323	13102
1266216	Kondagaon	Kondagaon	Kondagaon	Kondagaon	Chhattisgarh	Chhattisgarh	19.5908	81.6640	30921
10704841	Koni	Koni	Bilaspur	Bilaspur	Chhattisgarh	Chhattisgarh	22.1217	82.1336	7065
13156952	Koora	Koora	Raipur	Raipur	Chhattisgarh	Chhattisgarh	21.4324	81.6653	8857
1266122	Korba	कोरबा जिला	Korba	Korba	Chhattisgarh	Chhattisgarh	22.3458	82.6963	419146
1266051	Kota	कोटा	Bilaspur	Bilaspur	Chhattisgarh	Chhattisgarh	22.2951	82.0237	18405
1266029	Kotaparh	Kotaparh	Chhattisgarh	Chhattisgarh	Chhattisgarh	Chhattisgarh	19.1426	82.3254	16326
1266022	Kotba	Kotba	Jashpur	Jashpur	Chhattisgarh	Chhattisgarh	22.4394	83.7400	6805
1265660	Kumhari	Kumhari	Durg	Durg	Chhattisgarh	Chhattisgarh	21.2667	81.5167	38334
1265583	Kunkuri	कुनकुरी	Jashpur	Jashpur	Chhattisgarh	Chhattisgarh	22.7420	83.9510	13846
1265472	Kurud	कुरुद	Dhamtari	Dhamtari	Chhattisgarh	Chhattisgarh	20.8307	81.7221	13783
1265440	Kusmi	Kusmi	Balrampur	Balrampur	Chhattisgarh	Chhattisgarh	23.2839	83.9083	7448
1265256	Lakhanpur	Lakhanpur	Surguja	Surguja	Chhattisgarh	Chhattisgarh	22.9879	83.0356	6270
1264992	Lawan	Lawan	Baloda Bazar	Baloda Bazar	Chhattisgarh	Chhattisgarh	21.6414	82.3412	8984
1264966	Lelanga	Lelanga	Raigarh	Raigarh	Chhattisgarh	Chhattisgarh	22.3920	83.5808	8208
1264841	Lohara	Lohara	Kabeerdham	Kabeerdham	Chhattisgarh	Chhattisgarh	21.8500	81.1333	7017
1264757	Lormi	Lormi	Mungeli	Mungeli	Chhattisgarh	Chhattisgarh	22.2743	81.7018	15156
1264511	Magarlor	Magarlor	Dhamtari	Dhamtari	Chhattisgarh	Chhattisgarh	20.7494	81.8515	6280
1264414	Mahasamund	Mahasamund	Mahasamund	Mahasamund	Chhattisgarh	Chhattisgarh	21.1074	82.0948	54413
1264101	Malhar	Malhar	Bilaspur	Bilaspur	Chhattisgarh	Chhattisgarh	21.8927	82.2832	8505
13156955	Mana-Camp	Mana-Camp	Raipur	Raipur	Chhattisgarh	Chhattisgarh	21.1940	81.7170	11953
13156956	Mandir Hasaud	Mandir Hasaud	Raipur	Raipur	Chhattisgarh	Chhattisgarh	21.2237	81.7676	12807
11185818	Manendragarh	Manendragarh	Manendragarh Chirimiri Bharatpur	Manendragarh Chirimiri Bharatpur	Chhattisgarh	Chhattisgarh	23.2134	82.2023	33071
1263487	Maro	Maro	Bemetara	Bemetara	Chhattisgarh	Chhattisgarh	21.8666	81.8589	6596
13156948	Mehmand	Mehmand	Bilaspur	Bilaspur	Chhattisgarh	Chhattisgarh	22.0372	82.1961	8231
1262484	Mungeli	Mungeli	Mungeli	Mungeli	Chhattisgarh	Chhattisgarh	22.0657	81.6854	36450
1262167	Nagri	नगरी	Dhamtari	Dhamtari	Chhattisgarh	Chhattisgarh	20.3465	81.9600	13308
13156939	Nai-Ledri	Nai-Ledri	Manendragarh Chirimiri Bharatpur	Manendragarh Chirimiri Bharatpur	Chhattisgarh	Chhattisgarh	23.1771	82.1992	5334
10707024	Naila	Naila	Janjgir-Champa	Janjgir-Champa	Chhattisgarh	Chhattisgarh	22.0207	82.5666	40561
1261870	Narayanpur	Narayanpur	Narayanpur	Narayanpur	Chhattisgarh	Chhattisgarh	19.7179	81.2444	22106
1261798	Narharpur	Narharpur	Uttar Bastar Kanker	Uttar Bastar Kanker	Chhattisgarh	Chhattisgarh	20.4489	81.6200	6500
8858051	Nawagarh	Nawagarh	Bemetara	Bemetara	Chhattisgarh	Chhattisgarh	21.9008	81.6135	10541
1261604	Nawapara	Nawapara	Raipur	Raipur	Chhattisgarh	Chhattisgarh	20.9717	81.8588	29315
13156951	Naya Baradwar	Naya Baradwar	Sakti	Sakti	Chhattisgarh	Chhattisgarh	22.0101	82.8177	8793
10719792	Pakhanjur	Pakhanjur	Uttar Bastar Kanker	Uttar Bastar Kanker	Chhattisgarh	Chhattisgarh	20.0325	80.6211	10201
1260774	Palari	Palari	Baloda Bazar	Baloda Bazar	Chhattisgarh	Chhattisgarh	21.5363	82.1586	8567
1260719	Pali	Pali	Korba	Korba	Chhattisgarh	Chhattisgarh	22.3775	82.3259	5514
1260556	Pandaria	Pandaria	Kabeerdham	Kabeerdham	Chhattisgarh	Chhattisgarh	22.2249	81.4099	16165
1260555	Pandatarai	Pandatarai	Kabeerdham	Kabeerdham	Chhattisgarh	Chhattisgarh	22.1871	81.3281	11000
1260414	Paparhahandi	Paparhahandi	Chhattisgarh	Chhattisgarh	Chhattisgarh	Chhattisgarh	19.3333	82.5167	9390
1260372	Parasgaon	Parasgaon	Kondagaon	Kondagaon	Chhattisgarh	Chhattisgarh	19.8622	81.6404	6306
1260235	Partabpur	Partabpur	Surajpur	Surajpur	Chhattisgarh	Chhattisgarh	23.4851	83.2101	5635
1260210	Pasan	Pasan	Korba	Korba	Chhattisgarh	Chhattisgarh	22.8441	82.1982	30928
1260176	Patan	Patan	Durg	Durg	Chhattisgarh	Chhattisgarh	21.0333	81.5333	10133
1260141	Pathalgaon	Pathalgaon	Jashpur	Jashpur	Chhattisgarh	Chhattisgarh	22.5566	83.4635	16613
1260130	Patharia	Patharia	Mungeli	Mungeli	Chhattisgarh	Chhattisgarh	22.0185	81.8351	6349
1259924	Pendra	Pendra	Gaurella Pendra Marwahi	Gaurella Pendra Marwahi	Chhattisgarh	Chhattisgarh	22.7755	81.9597	14120
1259505	Pithora	Pithora	Mahasamund	Mahasamund	Chhattisgarh	Chhattisgarh	21.2502	82.5171	8428
10708105	Rahud	Rahud	Janjgir-Champa	Janjgir-Champa	Chhattisgarh	Chhattisgarh	21.8126	82.5063	6160
1259005	Raigarh	रायगढ	Raigarh	Raigarh	Chhattisgarh	Chhattisgarh	21.8976	83.3966	150019
1259003	Raighar	Raighar	Chhattisgarh	Chhattisgarh	Chhattisgarh	Chhattisgarh	19.8878	82.0718	5936
1258980	Raipur	रायपुर	Raipur	Raipur	Chhattisgarh	Chhattisgarh	21.2333	81.6333	1027264
1258831	Raj-Nandgaon	Raj-Nandgaon	Raj Nandgaon	Raj Nandgaon	Chhattisgarh	Chhattisgarh	21.0969	81.0289	163114
8846373	Rajgamar	Rajgamar	Korba	Korba	Chhattisgarh	Chhattisgarh	22.3820	82.8330	11544
1258857	Rajim	Rajim	Gariyaband	Gariyaband	Chhattisgarh	Chhattisgarh	20.9635	81.8799	14090
1258731	Ramanuj Ganj	Ramanuj Ganj	Balrampur	Balrampur	Chhattisgarh	Chhattisgarh	23.8064	83.6998	11893
1258362	Ratanpur	Ratanpur	Bilaspur	Bilaspur	Chhattisgarh	Chhattisgarh	22.2866	82.1682	24636
10444140	Rawan	Rawan	Baloda Bazar	Baloda Bazar	Chhattisgarh	Chhattisgarh	21.6840	82.0874	5100
1257733	Saja	Saja	Bemetara	Bemetara	Chhattisgarh	Chhattisgarh	21.6667	81.3167	5257
1257681	Sakri	Sakri	Bilaspur	Bilaspur	Chhattisgarh	Chhattisgarh	22.1054	82.0821	12861
1257673	Sakti	Sakti	Sakti	Sakti	Chhattisgarh	Chhattisgarh	22.0266	82.9609	21955
1257279	Saragaon	Saragaon	Janjgir-Champa	Janjgir-Champa	Chhattisgarh	Chhattisgarh	21.9865	82.7558	7216
1257259	Saraipali	Saraipali	Mahasamund	Mahasamund	Chhattisgarh	Chhattisgarh	21.3153	83.0063	20043
1257242	Sarangarh	Sarangarh	Sarangarh Bilaigarh	Sarangarh Bilaigarh	Chhattisgarh	Chhattisgarh	21.5861	83.0785	14954
10728723	Sargaon	Sargaon	Mungeli	Mungeli	Chhattisgarh	Chhattisgarh	21.9009	81.9772	7484
1257172	Saria	Saria	Sarangarh Bilaigarh	Sarangarh Bilaigarh	Chhattisgarh	Chhattisgarh	21.6401	83.3631	6927
1256820	Seorinarayan	Seorinarayan	Janjgir-Champa	Janjgir-Champa	Chhattisgarh	Chhattisgarh	21.7205	82.5934	9707
13156942	Shivnandanpur	Shivnandanpur	Surajpur	Surajpur	Chhattisgarh	Chhattisgarh	23.1902	82.9532	6567
13156959	Shivpur Charcha	Shivpur Charcha	Koriya	Koriya	Chhattisgarh	Chhattisgarh	23.3289	82.5281	23514
8985916	Siltara	Siltara	Raipur	Raipur	Chhattisgarh	Chhattisgarh	21.3812	81.6638	10721
1256245	Simga	सिमगा	Baloda Bazar	Baloda Bazar	Chhattisgarh	Chhattisgarh	21.6281	81.7038	16027
10704820	Sirgitti	Sirgitti	Bilaspur	Bilaspur	Chhattisgarh	Chhattisgarh	22.0471	82.1487	18428
12519091	Sitapur	Sitapur	Surguja	Surguja	Chhattisgarh	Chhattisgarh	22.7807	83.4955	9361
11876655	Sukma	Sukma	Sukma	Sukma	Chhattisgarh	Chhattisgarh	18.3274	81.6262	13926
1255381	Surajpur	Surajpur	Surajpur	Surajpur	Chhattisgarh	Chhattisgarh	23.2135	82.8684	20189
1255212	Takhatpur	तखतपुर	Bilaspur	Bilaspur	Chhattisgarh	Chhattisgarh	22.1291	81.8696	19968
13156950	Than-Khamharia	Than-Khamharia	Bemetara	Bemetara	Chhattisgarh	Chhattisgarh	21.8005	81.3381	8373
13156960	Tilda Newra	Tilda Newra	Raipur	Raipur	Chhattisgarh	Chhattisgarh	21.5532	81.8019	36682
1254092	Tumgaon	Tumgaon	Mahasamund	Mahasamund	Chhattisgarh	Chhattisgarh	21.1912	82.1230	7394
10708425	Tundra	Tundra	Baloda Bazar	Baloda Bazar	Chhattisgarh	Chhattisgarh	21.6769	82.6092	8211
1253860	Umarkot	Umarkot	Chhattisgarh	Chhattisgarh	Chhattisgarh	Chhattisgarh	19.6653	82.2063	28993
1253656	Utai	Utai	Durg	Durg	Chhattisgarh	Chhattisgarh	21.1167	81.3833	8752
13156953	Visrampuree	Visrampuree	Kondagaon	Kondagaon	Chhattisgarh	Chhattisgarh	20.0791	81.7720	9641
8446740	Wadrupnagar	Wadrupnagar	Balrampur	Balrampur	Chhattisgarh	Chhattisgarh	23.7664	83.2064	6048
1278768	Amli	Amli	Dadra & Nagar Haveli	Dadra & Nagar Haveli	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.2833	73.0167	33369
1275940	Bhimpur	Bhimpur	Daman District	Daman District	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.4500	72.8833	10936
1273770	Dabhel	Dabhel	Daman District	Daman District	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.4095	72.8834	52578
1273727	Dadra	Dadra	Dadra & Nagar Haveli	Dadra & Nagar Haveli	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.3250	72.9662	13039""",
        """1273618	Daman	दमण	Daman District	Daman District	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.4143	72.8324	44282
1272502	Diu	दिउ	Diu	Diu	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.7141	70.9822	23991
13156970	Dunetha	Dunetha	Daman District	Daman District	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.4294	72.8509	12470
13156972	Kadaiya	Kadaiya	Daman District	Daman District	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.4645	72.8543	12717
1267116	Khali Kachigam	Khali Kachigam	Daman District	Daman District	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.3833	72.8667	18434
1263452	Marwad	Marwad	Daman District	Daman District	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.4376	72.8322	7443
1263424	Mashat	Mashat	Dadra & Nagar Haveli	Dadra & Nagar Haveli	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.2451	73.0084	12139
13665129	Nani Daman	Nani Daman	Daman District	Daman District	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.4143	72.8324	62000
1261767	Naroli	Naroli	Dadra & Nagar Haveli	Dadra & Nagar Haveli	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.2735	72.9417	16260
1258771	Rakholi	Rakholi	Dadra & Nagar Haveli	Dadra & Nagar Haveli	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.2167	73.0333	8339
13156971	Samarvarni	Samarvarni	Dadra & Nagar Haveli	Dadra & Nagar Haveli	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.2563	73.0080	12553
1256259	Silvassa	सिलवास	Dadra & Nagar Haveli	Dadra & Nagar Haveli	Dadra and Nagar Haveli and Daman and Diu	Dadra and Nagar Haveli and Daman and Diu	20.2739	72.9967	98265
10265188	Ali	Ali	South East	South East	Delhi	दिल्ली	28.5161	77.3099	27169
1279005	Alipur	Alipur	North Delhi	North Delhi	Delhi	दिल्ली	28.7986	77.1331	20736
13156988	Asola	Asola	South Delhi	South Delhi	Delhi	दिल्ली	28.4573	77.1841	13275
10263042	Auhammadpur Majri	Auhammadpur Majri	North West Delhi	North West Delhi	Delhi	दिल्ली	28.7292	77.0383	17462
13157005	Aya Nagar	Aya Nagar	South Delhi	South Delhi	Delhi	दिल्ली	28.4720	77.1327	33123
10263054	Bakarwala	Bakarwala	West Delhi	West Delhi	Delhi	दिल्ली	28.6678	77.0201	18122
10261492	Bakhtawarpur	Bakhtawarpur	North Delhi	North Delhi	Delhi	दिल्ली	28.8234	77.1754	12716
10261428	Bankner	Bankner	North Delhi	North Delhi	Delhi	दिल्ली	28.8525	77.0787	14788
10261491	Bankoli	Bankoli	North Delhi	North Delhi	Delhi	दिल्ली	28.8120	77.1412	5339
10263061	Baprola	Baprola	West Delhi	West Delhi	Delhi	दिल्ली	28.6413	77.0142	52744
13156990	Baqiabad	Baqiabad	North East Delhi	North East Delhi	Delhi	दिल्ली	28.7325	77.2469	14429
10261414	Barwala	Barwala	North Delhi	North Delhi	Delhi	दिल्ली	28.7613	77.0628	8948
1276663	Bawana	Bawana	North Delhi	North Delhi	Delhi	दिल्ली	28.7982	77.0343	73680
10263049	Begampur	Begampur	North West Delhi	North West Delhi	Delhi	दिल्ली	28.7265	77.0669	53682
10263167	Bhalswa Jahangirpur	Bhalswa Jahangirpur	North Delhi	North Delhi	Delhi	दिल्ली	28.7356	77.1668	197148
13156998	Bhati	Bhati	South Delhi	South Delhi	Delhi	दिल्ली	28.4295	77.2257	18864
10261427	Bhorgarh	Bhorgarh	North Delhi	North Delhi	Delhi	दिल्ली	28.8293	77.0952	8627
10261509	Burari	Burari	Central Delhi	Central Delhi	Delhi	दिल्ली	28.7557	77.1994	146190
13156979	Chandan Hola	Chandan Hola	South Delhi	South Delhi	Delhi	दिल्ली	28.4685	77.1831	6780
1274336	Chhatarpur	Chhatarpur	South Delhi	South Delhi	Delhi	दिल्ली	28.4985	77.1825	46776
10263076	Chhawala	Chhawala	South West Delhi	South West Delhi	Delhi	दिल्ली	28.5628	77.0033	14662
13156987	Chilla Saroda Khadar	Chilla Saroda Khadar	East Delhi	East Delhi	Delhi	दिल्ली	28.5876	77.3036	11743
10265161	Chilla Soroda Bangar	Chilla Soroda Bangar	East Delhi	East Delhi	Delhi	दिल्ली	28.5957	77.3019	83217
10265162	Dalupura	Dalupura	East Delhi	East Delhi	Delhi	दिल्ली	28.6057	77.3190	154791
10261406	Daryapur Kalan	Daryapur Kalan	North Delhi	North Delhi	Delhi	दिल्ली	28.8140	77.0111	6310
13157001	Dayal Pur	Dayal Pur	North East Delhi	North East Delhi	Delhi	दिल्ली	28.7175	77.2651	20589
1273294	Delhi	दिल्ली	Delhi	दिल्ली	Delhi	दिल्ली	28.6519	77.2315	11034555
1273292	Delhi Cantonment	Delhi Cantonment	New Delhi	नई दिल्ली	Delhi	दिल्ली	28.6000	77.1333	110351
10263232	Deoli	Deoli	South Delhi	South Delhi	Delhi	दिल्ली	28.5025	77.2312	169122
1273171	Dera Mandi	Dera Mandi	South Delhi	South Delhi	Delhi	दिल्ली	28.4360	77.1760	16725
13156983	Fateh Pur Beri	Fateh Pur Beri	South Delhi	South Delhi	Delhi	दिल्ली	28.4577	77.1788	8861
13157006	Gharonda Neemka Bangar	Gharonda Neemka Bangar	East Delhi	East Delhi	Delhi	दिल्ली	28.6164	77.2880	37876
10265220	Gharroli	Gharroli	East Delhi	East Delhi	Delhi	दिल्ली	28.6167	77.3321	92540
10263048	Gheora	Gheora	North West Delhi	North West Delhi	Delhi	दिल्ली	28.6941	77.0016	6876
13156991	Ghitorni	Ghitorni	New Delhi	नई दिल्ली	Delhi	दिल्ली	28.4948	77.1440	14893
10263066	Hashtsal	Hashtsal	West Delhi	West Delhi	Delhi	दिल्ली	28.6341	77.0577	176877
10261499	Ibrahimpur	Ibrahimpur	North Delhi	North Delhi	Delhi	दिल्ली	28.7757	77.1777	10614
1443379	Jafarpur Kalan	Jafarpur Kalan	South West Delhi	South West Delhi	Delhi	दिल्ली	28.5900	76.9205	6573
1443367	Jharoda Kalan	Jharoda Kalan	South West Delhi	South West Delhi	Delhi	दिल्ली	28.6526	76.9521	19578
10263301	Jharoda Mazra Burari	Jharoda Mazra Burari	Central Delhi	Central Delhi	Delhi	दिल्ली	28.7301	77.2091	22878
13156985	Jona Pur	Jona Pur	South Delhi	South Delhi	Delhi	दिल्ली	28.4661	77.1538	10635
10261502	Kadipur	Kadipur	North Delhi	North Delhi	Delhi	दिल्ली	28.7740	77.1631	18369
13157007	Kamal Pur Majra Burari	Kamal Pur Majra Burari	Central Delhi	Central Delhi	Delhi	दिल्ली	28.7467	77.1935	43086
10263051	Kamaruddinnagar	Kamaruddinnagar	West Delhi	West Delhi	Delhi	दिल्ली	28.6770	77.0537	25126
10263040	Kanjhawala	Kanjhawala	North West Delhi	North West Delhi	Delhi	दिल्ली	28.7368	77.0052	10331
10263097	Kapas Herd	Kapas Herd	New Delhi	नई दिल्ली	Delhi	दिल्ली	28.5261	77.0840	74073
10263041	Karala	Karala	North West Delhi	North West Delhi	Delhi	दिल्ली	28.7355	77.0352	35730
13157012	Khajoori Khas	Khajoori Khas	North East Delhi	North East Delhi	Delhi	दिल्ली	28.7096	77.2587	76640
13156980	Khan Pur Dhani	Khan Pur Dhani	North East Delhi	North East Delhi	Delhi	दिल्ली	28.7100	77.2830	6994
10261420	Khera Kalan	Khera Kalan	North Delhi	North Delhi	Delhi	दिल्ली	28.7745	77.1172	8252
10261421	Khera Khurd	Khera Khurd	North Delhi	North Delhi	Delhi	दिल्ली	28.7755	77.0997	9777
10263153	Kirari Sulemannagar	Kirari Sulemannagar	North West Delhi	North West Delhi	Delhi	दिल्ली	28.6974	77.0648	283211
10265219	Kondli	Kondli	East Delhi	East Delhi	Delhi	दिल्ली	28.6117	77.3267	38207
13156981	Kotla Mahigiran	Kotla Mahigiran	South East	South East	Delhi	दिल्ली	28.5367	77.2807	7376
13156994	Kusum Pur	Kusum Pur	New Delhi	नई दिल्ली	Delhi	दिल्ली	28.5547	77.1573	17028
10555107	Ladpur	Ladpur	North West Delhi	North West Delhi	Delhi	दिल्ली	28.7381	76.9953	5529
10261507	Libaspur	Libaspur	North Delhi	North Delhi	Delhi	दिल्ली	28.7509	77.1465	44375
11072585	Maidan Garhi	Maidan Garhi	South Delhi	South Delhi	Delhi	दिल्ली	28.5003	77.2056	11111
10263098	Malakpur Kohi Rangpur	Malakpur Kohi Rangpur	New Delhi	नई दिल्ली	Delhi	दिल्ली	28.5403	77.1208	23726
10265071	Mandoli	Mandoli	Shahdara	Shahdara	Delhi	दिल्ली	28.7028	77.3100	120417
13156999	Mir Pur Turk	Mir Pur Turk	North East Delhi	North East Delhi	Delhi	दिल्ली	28.7049	77.2642	19098
10265943	Mithepur	Mithepur	South East	South East	Delhi	दिल्ली	28.4974	77.3186	69837
1443377	Mitraon	Mitraon	South West Delhi	South West Delhi	Delhi	दिल्ली	28.6062	76.9460	6512
10265190	Molarband	Molarband	South East	South East	Delhi	दिल्ली	28.5029	77.3144	91402
10263044	Mubarakpur Dobas	Mubarakpur Dobas	North West Delhi	North West Delhi	Delhi	दिल्ली	28.7098	77.0394	12043
10263165	Mukandpur	Mukandpur	Central Delhi	Central Delhi	Delhi	दिल्ली	28.7394	77.1831	57135
10263053	Mundka	Mundka	West Delhi	West Delhi	Delhi	दिल्ली	28.6801	77.0298	54541
1262111	Najafgarh	नजफगढ़	South West Delhi	South West Delhi	Delhi	दिल्ली	28.6092	76.9798	1365000
1261913	Nangloi Jat	Nangloi Jat	West Delhi	West Delhi	Delhi	दिल्ली	28.6796	77.0680	205596
1261809	Narela	Narela	North Delhi	North Delhi	Delhi	दिल्ली	28.8527	77.0929	800000
13156993	Neb Sarai	Neb Sarai	South Delhi	South Delhi	Delhi	दिल्ली	28.5084	77.2006	15640
1261481	New Delhi	नई दिल्ली	New Delhi	नई दिल्ली	Delhi	दिल्ली	28.6214	77.2148	317797
10263055	Nilithi	Nilithi	West Delhi	West Delhi	Delhi	दिल्ली	28.6520	77.0564	43371
13157008	Nithari	Nithari	North West Delhi	North West Delhi	Delhi	दिल्ली	28.7049	77.0529	50464
9915003	Outabgarh	Outabgarh	North West Delhi	North West Delhi	Delhi	दिल्ली	28.8010	76.9616	7639
10261416	Pehladpur Bangar	Pehladpur Bangar	North Delhi	North Delhi	Delhi	दिल्ली	28.7506	77.0810	22968
13157011	Pul Pehlad	Pul Pehlad	South East	South East	Delhi	दिल्ली	28.4994	77.2910	69657
10263050	Puth Kalan	Puth Kalan	North West Delhi	North West Delhi	Delhi	दिल्ली	28.7116	77.0789	96002
10261413	Puth Khurd	Puth Khurd	North Delhi	North Delhi	Delhi	दिल्ली	28.7700	77.0494	10654
13156986	Raj Pur Khurd	Raj Pur Khurd	South Delhi	South Delhi	Delhi	दिल्ली	28.4945	77.1908	11161
13157000	Raja Pur Khurd	Raja Pur Khurd	West Delhi	West Delhi	Delhi	दिल्ली	28.6352	77.0330	19312
10263046	Rani Khera	Rani Khera	North West Delhi	North West Delhi	Delhi	दिल्ली	28.7060	77.0258	16402
10263096	Rijokri	Rijokri	New Delhi	नई दिल्ली	Delhi	दिल्ली	28.5139	77.1151	19148
1443381	Roshanpura	Roshanpura	South West Delhi	South West Delhi	Delhi	दिल्ली	28.6006	76.9892	57217
10263300	Sadatpur Gujran	Sadatpur Gujran	North East Delhi	North East Delhi	Delhi	दिल्ली	28.7283	77.2482	97641
10263162	Sahibabad Daulotpur	Sahibabad Daulotpur	North Delhi	North Delhi	Delhi	दिल्ली	28.7471	77.1146	54773
13156984	Saidabad	Saidabad	South East	South East	Delhi	दिल्ली	28.5278	77.2899	10168
10263234	Saiyad-ul-ajaib	Saiyad-ul-ajaib	South Delhi	South Delhi	Delhi	दिल्ली	28.5192	77.2035	17914
1257567	Samalka	Samalka	New Delhi	नई दिल्ली	Delhi	दिल्ली	28.5350	77.0908	17076
13157004	Shafi Pur Ranhola	Shafi Pur Ranhola	West Delhi	West Delhi	Delhi	दिल्ली	28.6573	77.0400	31944
10261418	Siraspur	Siraspur	North Delhi	North Delhi	Delhi	दिल्ली	28.7582	77.1309	30445
13156992	Sultan Pur	Sultan Pur	South Delhi	South Delhi	Delhi	दिल्ली	28.4956	77.1611	15160
13157013	Sultan Pur Majra	Sultan Pur Majra	North West Delhi	North West Delhi	Delhi	दिल्ली	28.6897	77.0765	181554
13157009	Taj Pul	Taj Pul	South East	South East	Delhi	दिल्ली	28.4948	77.3059	68796
10263233	Tighri	Tighri	South Delhi	South Delhi	Delhi	दिल्ली	28.5123	77.2408	46974
10261430	Tikri Khurd	Tikri Khurd	North Delhi	North Delhi	Delhi	दिल्ली	28.8354	77.1195	13772
13156989	Tilang Pur Kotla	Tilang Pur Kotla	West Delhi	West Delhi	Delhi	दिल्ली	28.6496	77.0272	13614
13156978	Tukhmir Pur	Tukhmir Pur	North East Delhi	North East Delhi	Delhi	दिल्ली	28.7193	77.2601	5658
8593721	Yamuna Vihar	Yamuna Vihar	North East Delhi	North East Delhi	Delhi	दिल्ली	28.6988	77.2737	10000
13157010	Ziauddin Pur	Ziauddin Pur	North East Delhi	North East Delhi	Delhi	दिल्ली	28.7087	77.2765	68993
1279045	Aldona	Aldona	North Goa	North Goa	Goa	Goa	15.5934	73.8748	6606
1278566	Anjuna	Anjuna	North Goa	North Goa	Goa	Goa	15.5800	73.7449	9636
13157019	Aquem	Aquem	South Goa	South Goa	Goa	Goa	15.2584	73.9857	6511
1278464	Arambol	Arambol	North Goa	North Goa	Goa	Goa	15.6868	73.7045	10000
1277477	Bambolim	Bambolim	North Goa	North Goa	Goa	Goa	15.4636	73.8531	6885
1277353	Bandora	Bandora	North Goa	North Goa	Goa	Goa	15.4082	73.9813	12819
1276472	Benaulim	Benaulim	South Goa	South Goa	Goa	Goa	15.2644	73.9281	11919
1272646	Bicholim	डिचोली	North Goa	North Goa	Goa	Goa	15.5932	73.9457	16986
1275253	Borim	Borim	North Goa	North Goa	Goa	Goa	15.3667	74.0000	8257
1273858	Calangute	Calangute	North Goa	North Goa	Goa	Goa	15.5439	73.7553	17446
13157024	Calapor	Calapor	North Goa	North Goa	Goa	Goa	15.4645	73.8466	14077
13157017	Candola	Candola	North Goa	North Goa	Goa	Goa	15.5205	73.9642	5354
1274989	Candolim	Candolim	North Goa	North Goa	Goa	Goa	15.5181	73.7626	9197
1274974	Carapur	Carapur	North Goa	North Goa	Goa	Goa	15.5659	73.9871	5575
1274961	Cavelossim	Cavelossim	South Goa	South Goa	Goa	Goa	15.1725	73.9419	11983
1274270	Chicalim	Chicalim	South Goa	South Goa	Goa	Goa	15.3984	73.8422	7787
13157025	Chimbel	Chimbel	North Goa	North Goa	Goa	Goa	15.4926	73.8747	15289
1274172	Chinchinim	Chinchinim	South Goa	South Goa	Goa	Goa	15.2145	73.9755	7355
1273848	Colovale	Colovale	North Goa	North Goa	Goa	Goa	15.6352	73.8243	5723
1273847	Colva	Colva	South Goa	South Goa	Goa	Goa	15.2798	73.9228	12000
13157020	Corlim	Corlim	North Goa	North Goa	Goa	Goa	15.4961	73.9339	6568
1273817	Cortalim	Cortalim	South Goa	South Goa	Goa	Goa	15.4025	73.9088	9080
1273793	Cuncolim	Cuncolim	South Goa	South Goa	Goa	Goa	15.1773	73.9939	16623
1273788	Curchorem	Curchorem	South Goa	South Goa	Goa	Goa	15.2635	74.1088	22730
1273784	Curti	कुर्ती	North Goa	North Goa	Goa	Goa	15.4167	74.0167	16385
1273783	Curtorim	Curtorim	South Goa	South Goa	Goa	Goa	15.2756	74.0216	12886
1273755	Dabolim	Dabolim	South Goa	South Goa	Goa	Goa	15.3991	73.8559	6700
1273367	Davorlim	Davorlim	South Goa	South Goa	Goa	Goa	15.2722	73.9924	15350
1271146	Goa Velha	ओल्ड गोय	North Goa	North Goa	Goa	Goa	15.4438	73.8857	5656
1270774	Guirim	Guirim	North Goa	North Goa	Goa	Goa	15.5755	73.8072	7057
1268806	Jua	Jua	North Goa	North Goa	Goa	Goa	15.5307	73.9505	5470
1268022	Kankon	Kankon	South Goa	South Goa	Goa	Goa	15.0270	74.0462	12444
1264588	Madgaon	Madgaon	South Goa	South Goa	Goa	Goa	15.2750	73.9579	87650
1264536	Madkai	Madkai	North Goa	North Goa	Goa	Goa	15.4142	73.9398	6215
1263840	Mandrem	Mandrem	North Goa	North Goa	Goa	Goa	15.6534	73.7227	8336
1263580	Mapusa	म्हापुसा	North Goa	North Goa	Goa	Goa	15.5915	73.8090	40122
1262768	Morjim	Morjim	North Goa	North Goa	Goa	Goa	15.6310	73.7390	6760
1263494	Mormugao	Mormugao	South Goa	South Goa	Goa	Goa	15.3891	73.8149	102345""",
        """13157021	Murda	Murda	North Goa	North Goa	Goa	Goa	15.4802	73.8544	7517
1261660	Navelim	Navelim	North Goa	North Goa	Goa	Goa	15.5333	73.9833	12469
1261661	Navelim	Navelim	South Goa	South Goa	Goa	Goa	15.2589	73.9664	12323
1261500	Nerul	Nerul	North Goa	North Goa	Goa	Goa	15.5103	73.7809	5042
1261111	Nuvem	Nuvem	South Goa	South Goa	Goa	Goa	15.3174	73.9387	9288
10938241	Onda	Onda	North Goa	North Goa	Goa	Goa	15.5564	74.0585	5863
1260691	Palle	Palle	North Goa	North Goa	Goa	Goa	15.4667	74.0833	6043
1260607	Panjim	पणजी	North Goa	North Goa	Goa	Goa	15.4957	73.8262	70991
13157026	Penha de Franca	Penha de Franca	North Goa	North Goa	Goa	Goa	15.5170	73.8354	15342
1259869	Pernem	परनेम	North Goa	North Goa	Goa	Goa	15.7230	73.7951	5555
1259690	Pilerne	Pilerne	North Goa	North Goa	Goa	Goa	15.5335	73.7953	5827
1259429	Ponda	पोंडा	North Goa	North Goa	Goa	Goa	15.4034	74.0152	22664
1259315	Priol	Priol	North Goa	North Goa	Goa	Goa	15.4167	73.9833	8164
1259098	Quepem	Quepem	South Goa	South Goa	Goa	Goa	15.2128	74.0772	14795
1259094	Queula	Queula	North Goa	North Goa	Goa	Goa	15.3901	73.9856	6852
1259017	Raia	Raia	South Goa	South Goa	Goa	Goa	15.3050	73.9710	10706
13157022	Reis Magos	Reis Magos	North Goa	North Goa	Goa	Goa	15.5076	73.8097	8053
1257611	Saligao	Saligao	North Goa	North Goa	Goa	Goa	15.5536	73.7904	6280
13157018	Salvador do Mundo	Salvador do Mundo	North Goa	North Goa	Goa	Goa	15.5304	73.8363	6373
1257476	Sancoale	सांकवाल	South Goa	South Goa	Goa	Goa	15.3779	73.9035	21923
1257399	Sanguem	Sanguem	South Goa	South Goa	Goa	Goa	15.2290	74.1515	6444
1257347	Sanquelim	सांकेलिम	North Goa	North Goa	Goa	Goa	15.5642	74.0080	13651
1257316	Sanvordem	सांवर्डे	South Goa	South Goa	Goa	Goa	15.2627	74.1196	5103
13157023	Sao Jose de Areal	Sao Jose de Areal	South Goa	South Goa	Goa	Goa	15.2546	74.0146	10229
1256796	Serula	Serula	North Goa	North Goa	Goa	Goa	15.5477	73.8433	12908
1255844	Solim	Solim	North Goa	North Goa	Goa	Goa	15.6152	73.7674	10936
1255131	Taleigao	Taleigao	North Goa	North Goa	Goa	Goa	15.4692	73.8328	17148
1253672	Usgao	Usgao	North Goa	North Goa	Goa	Goa	15.4333	74.0667	12436
7302453	Vagator	Vagator	North Goa	North Goa	Goa	Goa	15.5977	73.7450	14986
1253471	Valpoi	वालपय	North Goa	North Goa	Goa	Goa	15.5324	74.1367	8532
1253401	Varca	Varca	South Goa	South Goa	Goa	Goa	15.2324	73.9431	5439
1253367	Vasco da Gama	Vasco da Gama	South Goa	South Goa	Goa	Goa	15.3958	73.8157	100485
1253230	Verna	Verna	South Goa	South Goa	Goa	Goa	15.3548	73.9245	6632
1252825	Xeldem	Xeldem	South Goa	South Goa	Goa	Goa	15.2500	74.0833	7434
11102685	Abrama	Abrama	Navsari	Navsari	Gujarat	गुजरात	20.8587	72.9065	21000
1279373	Adalaj	Adalaj	Gandhinagar	Gandhinagar	Gujarat	गुजरात	23.1645	72.5811	11957
1279332	Adri	Adri	Gir Somnath	Gir Somnath	Gujarat	गुजरात	20.9659	70.2886	6952
13157075	Ahmadabad Cantonment	Ahmadabad Cantonment	Ahmadabad	Ahmadabad	Gujarat	गुजरात	23.0477	72.6099	7588
1279233	Ahmedabad	अमदाबाद	Ahmadabad	Ahmadabad	Gujarat	गुजरात	23.0258	72.5873	6357693
1279213	Ahwa	Ahwa	The Dangs	The Dangs	Gujarat	गुजरात	20.7572	73.6863	15004
12196119	Alang	Alang	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.3988	72.1754	18480
13157080	Alikherva	Alikherva	Chhotaudepur	Chhotaudepur	Gujarat	गुजरात	22.2811	73.7179	8951
13157062	Amardad	Amardad	Porbandar	Porbandar	Gujarat	गुजरात	21.6971	69.7206	5872
13157126	Ambaji	Ambaji	Banas Kantha	Banas Kantha	Gujarat	गुजरात	24.3317	72.8456	17753
13157072	Ambaliyasan	Ambaliyasan	Mahesana	Mahesana	Gujarat	गुजरात	23.4499	72.4233	7072
13157064	Amboli	Amboli	Surat	Surat	Gujarat	गुजरात	21.2885	72.9506	6137
1278742	Amod	Amod	Bharuch	Bharuch	Gujarat	गुजरात	21.9932	72.8705	18742
1278715	Amreli	अमरेली	Amreli	Amreli	Gujarat	गुजरात	21.5998	71.2117	117967
1278707	Amroli	Amroli	Surat	Surat	Gujarat	गुजरात	21.2508	72.8388	17082
1278685	Anand	आणंद	Anand	Anand	Gujarat	गुजरात	22.5525	72.9552	209410
13157110	Anandpar	Anandpar	Rajkot	Rajkot	Gujarat	गुजरात	22.3220	70.8456	13483
13157123	Andada	Andada	Bharuch	Bharuch	Gujarat	गुजरात	21.6559	73.0215	16730
1278573	Anjar	Anjar	Kutch	Kutch	Gujarat	गुजरात	23.1132	70.0267	87183
11184132	Anklav	Anklav	Anand	Anand	Gujarat	गुजरात	22.3774	73.0007	21003
1278553	Ankleshwar	Ankleshwar	Bharuch	Bharuch	Gujarat	गुजरात	21.6324	72.9900	89457
13157133	Anklesvar INA	Anklesvar INA	Bharuch	Bharuch	Gujarat	गुजरात	21.6167	73.0276	24789
13157070	Antaliya	Antaliya	Navsari	Navsari	Gujarat	गुजरात	20.7653	72.9907	6936
13157092	Antarjal	Antarjal	Kutch	Kutch	Gujarat	गुजरात	23.0544	70.0831	11256
13157061	Arsodiya	Arsodiya	Gandhinagar	Gandhinagar	Gujarat	गुजरात	23.2490	72.5212	5859
13157119	Baben	Baben	Surat	Surat	Gujarat	गुजरात	21.1373	73.0965	15610
1278054	Babra	Babra	Amreli	Amreli	Gujarat	गुजरात	21.8458	71.3054	25270
1277924	Bagasra	Bagasra	Amreli	Amreli	Gujarat	गुजरात	21.4872	70.9552	34521
13157086	Bajwa	Bajwa	Vadodara	Vadodara	Gujarat	गुजरात	22.3681	73.1406	9611
13157101	Balitha	Balitha	Valsad	Valsad	Gujarat	गुजरात	20.3893	72.9135	12380
1277202	Bantva	Bantva	Junagadh	Junagadh	Gujarat	गुजरात	21.4882	70.0758	15291
1277196	Baola	Baola	Ahmadabad	Ahmadabad	Gujarat	गुजरात	22.8284	72.3636	42458
10801336	Bar	Bar	Mahisagar	Mahisagar	Gujarat	गुजरात	23.1628	73.4227	6000
1277022	Bardoli	Bardoli	Surat	Surat	Gujarat	गुजरात	21.1230	73.1115	60821
1277012	Bareja	Bareja	Ahmadabad	Ahmadabad	Gujarat	गुजरात	22.8486	72.5914	19690
13157127	Barwala	Barwala	Ahmadabad	Ahmadabad	Gujarat	गुजरात	22.2198	72.0675	17951
1276653	Bayad	Bayad	Arvalli	Arvalli	Gujarat	गुजरात	23.2234	73.2149	17886
12518923	Becharaji	Becharaji	Mahesana	Mahesana	Gujarat	गुजरात	23.4994	72.0447	12574
1276630	Bed	Bed	Jamnagar	Jamnagar	Gujarat	गुजरात	22.4310	69.8998	8229
1276627	Bedi	बेडी	Jamnagar	Jamnagar	Gujarat	गुजरात	22.5014	70.0436	21327
1276375	Bhabhar	Bhabhar	Banas Kantha	Banas Kantha	Gujarat	गुजरात	24.0717	71.5974	21894
1276370	Bhachau	Bhachau	Kutch	Kutch	Gujarat	गुजरात	23.2986	70.3428	39532
13157107	Bhadkodara	Bhadkodara	Bharuch	Bharuch	Gujarat	गुजरात	21.6042	73.0148	13233
10692175	Bhagal Jagana	Bhagal Jagana	Banas Kantha	Banas Kantha	Gujarat	गुजरात	24.1261	72.3862	6250
13157099	Bhagdawada	Bhagdawada	Valsad	Valsad	Gujarat	गुजरात	20.4334	72.9135	12291
13157117	Bhalpara	Bhalpara	Gir Somnath	Gir Somnath	Gujarat	गुजरात	20.9137	70.3870	14676
1276147	Bhanvad	Bhanvad	Devbhumi Dwarka	Devbhumi Dwarka	Gujarat	गुजरात	21.9305	69.7808	22142
13157056	Bharthana Kosad	Bharthana Kosad	Surat	Surat	Gujarat	गुजरात	21.2666	72.8709	5679
1276100	Bharuch	Bharuch	Bharuch	Bharuch	Gujarat	गुजरात	21.6948	72.9805	169007
13157069	Bhat	Bhat	Gandhinagar	Gandhinagar	Gujarat	गुजरात	23.1029	72.6360	6823
1276032	Bhavnagar	भावनगर	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.7629	72.1533	605882
1276013	Bhayavadar	Bhayavadar	Rajkot	Rajkot	Gujarat	गुजरात	21.8552	70.2479	19458
13157081	Bhilad	Bhilad	Valsad	Valsad	Gujarat	गुजरात	20.2767	72.8856	9022
1275966	Bhiloda	Bhiloda	Arvalli	Arvalli	Gujarat	गुजरात	23.7676	73.2470	16074
13157132	Bholav	Bholav	Bharuch	Bharuch	Gujarat	गुजरात	21.7197	73.0110	24605
1275812	Bhuj	भुज	Kutch	Kutch	Gujarat	गुजरात	23.2540	69.6693	148834
13157057	Bhurivel	Bhurivel	Tapi	Tapi	Gujarat	गुजरात	21.2259	73.5847	5730
1275610	Bilimora	Bilimora	Navsari	Navsari	Gujarat	गुजरात	20.7696	72.9613	510879
1275609	Bilkha	Bilkha	Junagadh	Junagadh	Gujarat	गुजरात	21.4415	70.6006	14421
12519105	Bodeli	Bodeli	Chhotaudepur	Chhotaudepur	Gujarat	गुजरात	22.2731	73.7158	12184
13157139	Bopal	Bopal	Ahmadabad	Ahmadabad	Gujarat	गुजरात	23.0334	72.4672	37635
11184276	Boriavi	Boriavi	Anand	Anand	Gujarat	गुजरात	22.6112	72.9328	19865
1275230	Borsad	Borsad	Anand	Anand	Gujarat	गुजरात	22.4079	72.8982	63377
1275218	Botad	Botad	Botad	Botad	Gujarat	गुजरात	22.1692	71.6667	130327
1274896	Chaklasi	Chaklasi	Kheda	Kheda	Gujarat	गुजरात	22.6532	72.9450	39581
1274874	Chalala	Chalala	Amreli	Amreli	Gujarat	गुजरात	21.4107	71.1662	17081
11186294	Chalthan	Chalthan	Surat	Surat	Gujarat	गुजरात	21.1542	72.9614	21795
1274807	Chanasma	Chanasma	Patan	Patan	Gujarat	गुजरात	23.7147	72.1128	15932
13157079	Chandrapur	Chandrapur	Morbi	Morbi	Gujarat	गुजरात	22.6035	70.9590	8906
13157128	Chanod	Chanod	Valsad	Valsad	Gujarat	गुजरात	20.3467	72.9283	18776
1274369	Chhala	Chhala	Gandhinagar	Gandhinagar	Gujarat	गुजरात	23.3078	72.7740	17323
10692195	Chhapi	Chhapi	Banas Kantha	Banas Kantha	Gujarat	गुजरात	24.0323	72.4006	8379
13157088	Chhapra	Chhapra	Navsari	Navsari	Gujarat	गुजरात	20.9253	72.9289	10147
13157036	Chhatral INA	Chhatral INA	Gandhinagar	Gandhinagar	Gujarat	गुजरात	23.2869	72.4380	10215
13157140	Chhaya	Chhaya	Porbandar	Porbandar	Gujarat	गुजरात	21.6288	69.6339	47699
13157130	Chhiri	Chhiri	Valsad	Valsad	Gujarat	गुजरात	20.3778	72.9411	18829
1274285	Chhota Udepur	Chhota Udepur	Chhotaudepur	Chhotaudepur	Gujarat	गुजरात	22.3040	74.0158	25787
1274235	Chikhli	Chikhli	Navsari	Navsari	Gujarat	गुजरात	20.7575	73.0627	7480
13157087	Chiloda	Chiloda	Gandhinagar	Gandhinagar	Gujarat	गुजरात	23.1027	72.6616	9735
1273970	Chorwad	Chorwad	Junagadh	Junagadh	Gujarat	गुजरात	21.0295	70.2330	22720
1273960	Chotila	Chotila	Surendranagar	Surendranagar	Gujarat	गुजरात	22.4235	71.1964	21364
1273766	Dabhoi	Dabhoi	Vadodara	Vadodara	Gujarat	गुजरात	22.1833	73.4333	56253
1273704	Dahegam	Dahegam	Gandhinagar	Gandhinagar	Gujarat	गुजरात	23.1690	72.8216	42632
13157090	Daheli	Daheli	Valsad	Valsad	Gujarat	गुजरात	20.2697	72.8788	10475
1273665	Dakor	Dakor	Kheda	Kheda	Gujarat	गुजरात	22.7527	73.1497	25658
1273593	Damnagar	Damnagar	Amreli	Amreli	Gujarat	गुजरात	21.6923	71.5175	17766
8593959	Dayapar	Dayapar	Kutch	Kutch	Gujarat	गुजरात	23.6337	68.9019	12000
1273334	Dediapada	Dediapada	Narmada	Narmada	Gujarat	गुजरात	21.6277	73.5903	9026
1272513	Deesa	Deesa	Banas Kantha	Banas Kantha	Gujarat	गुजरात	24.2561	72.1793	111160
13157077	Dehari	Dehari	Valsad	Valsad	Gujarat	गुजरात	20.1533	72.7414	7892
1273287	Delvada	Delvada	Gir Somnath	Gir Somnath	Gujarat	गुजरात	20.7754	71.0465	11912
1273104	Devgadh Bariya	Devgadh Bariya	Dohad	Dohad	Gujarat	गुजरात	22.7052	73.9088	21030
11184900	Devsar	Devsar	Navsari	Navsari	Gujarat	गुजरात	20.7851	72.9840	10346
1272970	Dhandhuka	Dhandhuka	Ahmadabad	Ahmadabad	Gujarat	गुजरात	22.3819	71.9866	32475
1272962	Dhanera	Dhanera	Banas Kantha	Banas Kantha	Gujarat	गुजरात	24.5097	72.0234	29578
1272881	Dharampur	Dharampur	Valsad	Valsad	Gujarat	गुजरात	20.5369	73.1737	24178
1272861	Dhari	Dhari	Amreli	Amreli	Gujarat	गुजरात	21.3285	71.0264	29346
1272816	Dhasa	Dhasa	Botad	Botad	Gujarat	गुजरात	21.8049	71.5159	14448
1272744	Dhola	Dhola	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.8813	71.7727	8206
1272733	Dholka	Dholka	Ahmadabad	Ahmadabad	Gujarat	गुजरात	22.7273	72.4413	80945
1272720	Dhoraji	Dhoraji	Rajkot	Rajkot	Gujarat	गुजरात	21.7336	70.4500	84545
1272701	Dhrangadhra	Dhrangadhra	Surendranagar	Surendranagar	Gujarat	गुजरात	22.9917	71.4679	75578
1272699	Dhrol	Dhrol	Jamnagar	Jamnagar	Gujarat	गुजरात	22.5670	70.4177	26496
1272660	Dhuwaran	Dhuwaran	Anand	Anand	Gujarat	गुजरात	22.2378	72.7591	11473
13157065	Digvijaygram	Digvijaygram	Jamnagar	Jamnagar	Gujarat	गुजरात	22.4319	69.8327	6161
1272488	Diyodar	Diyodar	Banas Kantha	Banas Kantha	Gujarat	गुजरात	24.1087	71.7740	14912
1273687	Dohad	Dohad	Dohad	Dohad	Gujarat	गुजरात	22.8328	74.2599	118846
1272202	Dungarpur	Dungarpur	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.2878	71.7556	6105
13157049	Dungarpur	Dungarpur	Junagadh	Junagadh	Gujarat	गुजरात	21.4454	70.4938	5039
1272140	Dwarka	Dwarka	Devbhumi Dwarka	Devbhumi Dwarka	Gujarat	गुजरात	22.2394	68.9678	38873
13157093	Freelandgunj	Freelandgunj	Dohad	Dohad	Gujarat	गुजरात	22.8384	74.2363	11657
1271839	Gadhada	Gadhada	Botad	Botad	Gujarat	गुजरात	21.9696	71.5783	29872
13157134	Gadkhol	Gadkhol	Bharuch	Bharuch	Gujarat	गुजरात	21.6438	73.0121	25332
13157106	Galpadar	Galpadar	Kutch	Kutch	Gujarat	गुजरात	23.0975	70.1251	13155
13157116	Gamdi	Gamdi	Anand	Anand	Gujarat	गुजरात	22.5722	72.9682	14582
1271722	Gandevi	Gandevi	Navsari	Navsari	Gujarat	गुजरात	20.8121	72.9981	16827""",
        """1271717	Gandhidham	Gandhidham	Kutch	Kutch	Gujarat	गुजरात	23.0833	70.1333	247992
1271715	Gandhinagar	गान्धीनगरम्	Gandhinagar	Gandhinagar	Gujarat	गुजरात	23.2167	72.6833	292797
1271533	Gariadhar	Gariadhar	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.5389	71.5774	35692
13157063	Ghanteshvar	Ghanteshvar	Rajkot	Rajkot	Gujarat	गुजरात	22.3364	70.7530	5874
1271285	Ghogha	Ghogha	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.6881	72.2763	12208
1271107	Godhra	गोधरा	Panch Mahals	Panch Mahals	Gujarat	गुजरात	22.7755	73.6149	143644
1270994	Gondal	Gondal	Rajkot	Rajkot	Gujarat	गुजरात	21.9607	70.8025	112197
13157115	Hadgood	Hadgood	Anand	Anand	Gujarat	गुजरात	22.5282	72.9785	14262
13157055	Hajira INA	Hajira INA	Surat	Surat	Gujarat	गुजरात	21.1130	72.6502	5562
1270474	Halol	Halol	Panch Mahals	Panch Mahals	Gujarat	गुजरात	22.5032	73.4724	64265
1270466	Halvad	Halvad	Morbi	Morbi	Gujarat	गुजरात	23.0152	71.1803	32024
1270413	Hansot	Hansot	Bharuch	Bharuch	Gujarat	गुजरात	21.5850	72.8076	12525
1270343	Harij	Harij	Patan	Patan	Gujarat	गुजरात	23.6936	71.9070	20253
1270099	Himatnagar	Himatnagar	Sabarkantha	Sabarkantha	Gujarat	गुजरात	23.5989	72.9660	81137
13157097	Ichchhapor	Ichchhapor	Surat	Surat	Gujarat	गुजरात	21.1931	72.7365	12097
1269818	Idar	ईदार	Sabarkantha	Sabarkantha	Gujarat	गुजरात	23.8414	73.0007	42306
1269612	Jafarabad	Jafarabad	Amreli	Amreli	Gujarat	गुजरात	20.8661	71.3661	27167
1269439	Jalalpore	Jalalpore	Navsari	Navsari	Gujarat	गुजरात	20.9490	72.8983	17325
1269350	Jambusar	Jambusar	Bharuch	Bharuch	Gujarat	गुजरात	22.0524	72.8007	43344
11185501	Jamjodhpur	Jamjodhpur	Jamnagar	Jamnagar	Gujarat	गुजरात	21.9022	70.0357	25892
1269317	Jamnagar	जामनगर	Jamnagar	Jamnagar	Gujarat	गुजरात	22.4729	70.0667	600943
1269190	Jarod	Jarod	Vadodara	Vadodara	Gujarat	गुजरात	22.4393	73.3347	7200
1269179	Jasdan	Jasdan	Rajkot	Rajkot	Gujarat	गुजरात	22.0371	71.2079	48483
1269070	Jetalsar	Jetalsar	Rajkot	Rajkot	Gujarat	गुजरात	21.7089	70.5769	14771
1269064	Jetpur	Jetpur	Chhotaudepur	Chhotaudepur	Gujarat	गुजरात	22.3447	73.8409	8446
1269065	Jetpur	Jetpur	Rajkot	Rajkot	Gujarat	गुजरात	21.7548	70.6235	118302
13157135	Jhadeshwar	Jhadeshwar	Bharuch	Bharuch	Gujarat	गुजरात	21.7136	73.0323	28148
1269023	Jhalod	Jhalod	Dohad	Dohad	Gujarat	गुजरात	23.1010	74.1554	28720
7303983	Jhulasan	Jhulasan	Mahesana	Mahesana	Gujarat	गुजरात	23.3286	72.4731	8000
1268866	Jodhpur	जोधपुर	Jamnagar	Jamnagar	Gujarat	गुजरात	21.9017	70.0327	47329
1268863	Jodiya Bandar	Jodiya Bandar	Jamnagar	Jamnagar	Gujarat	गुजरात	22.7167	70.2833	15788
1268773	Junagadh	Junagadh	Junagadh	Junagadh	Gujarat	गुजरात	21.5197	70.4598	319462
13157120	Kabilpor	Kabilpor	Navsari	Navsari	Gujarat	गुजरात	20.9508	72.9583	15699
1268680	Kadi	Kadi	Mahesana	Mahesana	Gujarat	गुजरात	23.2991	72.3336	81404
1268667	Kadod	Kadod	Surat	Surat	Gujarat	गुजरात	21.2172	73.2197	16747
9072777	Kadodara	Kadodara	Surat	Surat	Gujarat	गुजरात	21.1616	72.9623	27336
1268542	Kakosi	Kakosi	Patan	Patan	Gujarat	गुजरात	24.0040	72.3031	9734
1268450	Kalavad	Kalavad	Jamnagar	Jamnagar	Gujarat	गुजरात	22.2079	70.3834	28314
1268338	Kalol	Kalol	Gandhinagar	Gandhinagar	Gujarat	गुजरात	23.2466	72.4951	134426
1268339	Kalol	Kalol	Panch Mahals	Panch Mahals	Gujarat	गुजरात	22.6078	73.4627	25929
1268124	Kandla	Kandla	Kutch	Kutch	Gujarat	गुजरात	23.0333	70.2167	25845
11184277	Kanjari	Kanjari	Kheda	Kheda	Gujarat	गुजरात	22.6124	72.9211	17881
1268004	Kanodar	Kanodar	Banas Kantha	Banas Kantha	Gujarat	गुजरात	24.0893	72.3935	12389
13157136	Kansad	Kansad	Surat	Surat	Gujarat	गुजरात	21.0747	72.8789	28327
1267939	Kapadvanj	Kapadvanj	Kheda	Kheda	Gujarat	गुजरात	23.0230	73.0711	49308
13157073	Karachiya	Karachiya	Vadodara	Vadodara	Gujarat	गुजरात	22.3786	73.1328	7103
1267862	Karamsad	Karamsad	Anand	Anand	Gujarat	गुजरात	22.5424	72.9039	35285
8477241	Karjan	Karjan	Vadodara	Vadodara	Gujarat	गुजरात	22.0467	73.1181	30405
13157058	Karvad	Karvad	Valsad	Valsad	Gujarat	गुजरात	20.3563	72.9549	5746
1267495	Kathlal	Kathlal	Kheda	Kheda	Gujarat	गुजरात	22.8982	72.9928	22071
1267492	Kathor	Kathor	Surat	Surat	Gujarat	गुजरात	21.2885	72.9407	15311
1267454	Katpur	Katpur	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.0587	71.7946	8677
1267370	Kawant	Kawant	Chhotaudepur	Chhotaudepur	Gujarat	गुजरात	22.0928	74.0508	9553
1267227	Keshod	Keshod	Junagadh	Junagadh	Gujarat	गुजरात	21.3033	70.2486	76193
13157068	Kevadiya	Kevadiya	Narmada	Narmada	Gujarat	गुजरात	21.8856	73.7023	6788
1267091	Khambhaliya	Khambhaliya	Devbhumi Dwarka	Devbhumi Dwarka	Gujarat	गुजरात	22.2068	69.6503	41734
1267090	Khambhat	Khambhat	Anand	Anand	Gujarat	गुजरात	22.3174	72.6192	99164
13157124	Khapat	Khapat	Porbandar	Porbandar	Gujarat	गुजरात	21.6541	69.6126	16744
13157052	Kharach	Kharach	Bharuch	Bharuch	Gujarat	गुजरात	21.4544	72.9158	5436
13157096	Kharaghoda	Kharaghoda	Surendranagar	Surendranagar	Gujarat	गुजरात	23.1871	71.7266	11944
1266809	Kheda	Kheda	Kheda	Kheda	Gujarat	गुजरात	22.7522	72.6853	25575
1266806	Khedbrahma	Khedbrahma	Sabarkantha	Sabarkantha	Gujarat	गुजरात	24.0299	73.0463	29402
1266774	Kheralu	Kheralu	Mahesana	Mahesana	Gujarat	गुजरात	23.8853	72.6187	21843
13100428	Kim	कीम	Surat	Surat	Gujarat	गुजरात	21.4008	72.9268	18638
1266397	Kodinar	Kodinar	Gir Somnath	Gir Somnath	Gujarat	गुजरात	20.7939	70.7022	41492
1266087	Kosamba	Kosamba	Surat	Surat	Gujarat	गुजरात	21.4620	72.9584	33221
1265989	Kotharia	Kotharia	Rajkot	Rajkot	Gujarat	गुजरात	22.2344	70.8190	53794
1265605	Kundla	Kundla	Amreli	Amreli	Gujarat	गुजरात	21.3422	71.3063	76809
1265415	Kutiyana	Kutiyana	Porbandar	Porbandar	Gujarat	गुजरात	21.6241	69.9849	16877
1265225	Lakhtar	Lakhtar	Surendranagar	Surendranagar	Gujarat	गुजरात	22.8568	71.7884	14534
1265150	Lalpur	Lalpur	Jamnagar	Jamnagar	Gujarat	गुजरात	22.1907	69.9635	15076
1265022	Lathi	Lathi	Amreli	Amreli	Gujarat	गुजरात	21.7231	71.3884	22745
13157078	Lavachha	Lavachha	Valsad	Valsad	Gujarat	गुजरात	20.2965	72.9900	8549
1264921	Lilia	Lilia	Amreli	Amreli	Gujarat	गुजरात	21.5368	71.3636	10359
1264912	Limbdi	Limbdi	Surendranagar	Surendranagar	Gujarat	गुजरात	22.5651	71.8108	42769
1264700	Lunavada	Lunavada	Mahisagar	Mahisagar	Gujarat	गुजरात	23.1284	73.6104	36954
11185792	Madhapar	Madhapar	Kutch	Kutch	Gujarat	गुजरात	23.2376	69.6995	32293
1264398	Mahemdavad	Mahemdavad	Kheda	Kheda	Gujarat	गुजरात	22.8236	72.7555	35368
13157103	Mahendranagar	Mahendranagar	Morbi	Morbi	Gujarat	गुजरात	22.8401	70.8603	12565
1264389	Mahesana	Mahesana	Mahesana	Mahesana	Gujarat	गुजरात	23.5986	72.3847	190753
1264344	Mahudha	Mahudha	Kheda	Kheda	Gujarat	गुजरात	22.8208	72.9403	17722
1264326	Mahuva	Mahuva	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.0901	71.7690	98519
8477299	Mahuver	Mahuver	Navsari	Navsari	Gujarat	गुजरात	21.0267	72.8868	10749
11185798	Maktampur	Maktampur	Bharuch	Bharuch	Gujarat	गुजरात	21.7051	73.0119	10704
1264077	Maliya	Maliya	Morbi	Morbi	Gujarat	गुजरात	23.0930	70.7588	15964
1264033	Malpur	Malpur	Arvalli	Arvalli	Gujarat	गुजरात	23.3604	73.4660	6971
1263943	Manavadar	Manavadar	Junagadh	Junagadh	Gujarat	गुजरात	21.4981	70.1377	30850
1263918	Mandal	Mandal	Ahmadabad	Ahmadabad	Gujarat	गुजरात	23.2887	71.9185	13345
1263824	Mandvi	Mandvi	Kutch	Kutch	Gujarat	गुजरात	22.8328	69.3524	51376
1263826	Mandvi	Mandvi	Surat	Surat	Gujarat	गुजरात	21.2553	73.3041	18669
1263752	Mangrol	Mangrol	Junagadh	Junagadh	Gujarat	गुजरात	21.1227	70.1148	69779
1263666	Mankuwa	Mankuwa	Kutch	Kutch	Gujarat	गुजरात	23.2099	69.5676	11975
1263623	Mansa	Mansa	Gandhinagar	Gandhinagar	Gujarat	गुजरात	23.4256	72.6574	30347
1263201	Meghraj	Meghraj	Arvalli	Arvalli	Gujarat	गुजरात	23.4980	73.5135	11363
1263142	Mendarda	Mendarda	Junagadh	Junagadh	Gujarat	गुजरात	21.3211	70.4408	17166
13157074	Mirjhapar	Mirjhapar	Kutch	Kutch	Gujarat	गुजरात	23.2190	69.6336	7109
13157091	Mithapur	Mithapur	Devbhumi Dwarka	Devbhumi Dwarka	Gujarat	गुजरात	22.4141	69.0088	10508
1262958	Modasa	Modasa	Arvalli	Arvalli	Gujarat	गुजरात	23.4625	73.2986	67648
13157114	Mora	Mora	Surat	Surat	Gujarat	गुजरात	21.1783	72.6589	13924
1262775	Morvi	Morvi	Morbi	Morbi	Gujarat	गुजरात	22.8173	70.8377	210451
1262734	Morwa	Morwa	Panch Mahals	Panch Mahals	Gujarat	गुजरात	22.9047	73.8391	20168
13645562	Mota Natava	Mota Natava	Dohad	Dohad	Gujarat	गुजरात	23.1744	74.0446	6001
1262497	Mundra	Mundra	Kutch	Kutch	Gujarat	गुजरात	22.8392	69.7219	20338
1262292	Nadiad	Nadiad	Kheda	Kheda	Gujarat	गुजरात	22.6939	72.8616	225071
1262062	Naliya	Naliya	Kutch	Kutch	Gujarat	गुजरात	23.2606	68.8265	10587
13157089	Nanakwada	Nanakwada	Valsad	Valsad	Gujarat	गुजरात	20.6029	72.9220	10172
13157085	Nandej	Nandej	Ahmadabad	Ahmadabad	Gujarat	गुजरात	22.8956	72.6792	9176
13157111	Nandelav	Nandelav	Bharuch	Bharuch	Gujarat	गुजरात	21.7203	72.9960	13583
13157041	Nandesari INA	Nandesari INA	Vadodara	Vadodara	Gujarat	गुजरात	22.4062	73.0952	8290
1261795	Nari	Nari	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.7726	72.0728	9467
1261768	Naroda	Naroda	Ahmadabad	Ahmadabad	Gujarat	गुजरात	23.0704	72.6570	5366
12402415	Nasvadi	Nasvadi	Chhotaudepur	Chhotaudepur	Gujarat	गुजरात	22.0452	73.7316	8076
1261653	Navsari	Navsari	Navsari	Navsari	Gujarat	गुजरात	20.9424	72.9247	171109
1261084	Od	Od	Anand	Anand	Gujarat	गुजरात	22.6210	73.1172	23250
1261066	Okha	Okha	Devbhumi Dwarka	Devbhumi Dwarka	Gujarat	गुजरात	22.4676	69.0700	62052
1261050	Olpad	Olpad	Surat	Surat	Gujarat	गुजरात	21.3365	72.7516	14091
13157051	Orvad	Orvad	Valsad	Valsad	Gujarat	गुजरात	20.4527	72.9202	5420
1260933	Paddhari	Paddhari	Rajkot	Rajkot	Gujarat	गुजरात	22.4365	70.6016	10547
1260911	Padra	Padra	Vadodara	Vadodara	Gujarat	गुजरात	22.2398	73.0845	46660
1260777	Palanpur	Palanpur	Banas Kantha	Banas Kantha	Gujarat	गुजरात	24.1713	72.4383	141592
13157100	Palej	Palej	Vadodara	Vadodara	Gujarat	गुजरात	21.9155	73.0789	12334
1260707	Palitana	Palitana	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.5252	71.8231	64497
1260706	Paliyad	Paliyad	Botad	Botad	Gujarat	गुजरात	22.2576	71.5602	10862
13100429	Palod	Palod	Surat	Surat	Gujarat	गुजरात	21.3847	72.9584	7698
13157066	Parabada	Parabada	Sabarkantha	Sabarkantha	Gujarat	गुजरात	23.5977	72.9490	6255
1260335	Pardi	Pardi	Valsad	Valsad	Gujarat	गुजरात	20.5087	72.9457	28495
13157084	Pardi Kanade	Pardi Kanade	Surat	Surat	Gujarat	गुजरात	21.0939	72.8774	9167
13157053	Pardi Parnera	Pardi Parnera	Valsad	Valsad	Gujarat	गुजरात	20.5709	72.9506	5454
13157076	Pardi Sondhpur	Pardi Sondhpur	Valsad	Valsad	Gujarat	गुजरात	20.6199	72.9400	7833
1260281	Parnera	Parnera	Valsad	Valsad	Gujarat	गुजरात	20.5610	72.9485	12296
1260173	Patan	Patan	Patan	Patan	Gujarat	गुजरात	23.8507	72.1296	133737
11184587	Patdi	Patdi	Surendranagar	Surendranagar	Gujarat	गुजरात	23.1960	71.7917	17725
1259843	Pethapur	Pethapur	Gandhinagar	Gandhinagar	Gujarat	गुजरात	23.2631	72.6739	23497
1259841	Petlad	Petlad	Anand	Anand	Gujarat	गुजरात	22.4768	72.7999	55330
13100430	Pipodara	Pipodara	Surat	Surat	Gujarat	गुजरात	21.3605	72.9598	7765
1259395	Porbandar	पोरबंदर	Porbandar	Porbandar	Gujarat	गुजरात	21.6422	69.6093	152760
8541964	Prantij	Prantij	Sabarkantha	Sabarkantha	Gujarat	गुजरात	23.4361	72.8448	23596
1259069	Radhanpur	Radhanpur	Patan	Patan	Gujarat	गुजरात	23.8324	71.6047	39558
1258847	Rajkot	Rajkot	Rajkot	Rajkot	Gujarat	गुजरात	22.2916	70.7932	1390640
1258819	Rajpipla	Rajpipla	Narmada	Narmada	Gujarat	गुजरात	21.8667	73.5000	35392
1258795	Rajula	Rajula	Amreli	Amreli	Gujarat	गुजरात	21.0385	71.4434	38489
6417393	Ran	Ran	Devbhumi Dwarka	Devbhumi Dwarka	Gujarat	गुजरात	22.1786	69.3331	8648
1258534	Ranavav	Ranavav	Porbandar	Porbandar	Gujarat	गुजरात	21.6873	69.7448	46018
13157094	Ranoli	Ranoli	Vadodara	Vadodara	Gujarat	गुजरात	22.4007	73.1354	11726
1258425	Ranpur	Ranpur	Botad	Botad	Gujarat	गुजरात	22.3516	71.7118	16944
1258406	Rapar	Rapar	Kutch	Kutch	Gujarat	गुजरात	23.5727	70.6472	28407
13157131	Raval	Raval	Devbhumi Dwarka	Devbhumi Dwarka	Gujarat	गुजरात	21.9191	69.4818	19777
13157098	Ravapara	Ravapara	Morbi	Morbi	Gujarat	गुजरात	22.7956	70.8257	12206
13157105	Reliance Complex	Reliance Complex	Jamnagar	Jamnagar	Gujarat	गुजरात	22.3440	69.8590	12796
1258098	Roha	Roha	Kutch	Kutch	Gujarat	गुजरात	23.1965	69.2708	8664""",
        """1257901	Sachin	Sachin	Surat	Surat	Gujarat	गुजरात	21.0872	72.8815	28102
13157113	Saij	Saij	Gandhinagar	Gandhinagar	Gujarat	गुजरात	23.2183	72.5220	13882
13157060	Saktasanala	Saktasanala	Morbi	Morbi	Gujarat	गुजरात	22.7874	70.8033	5786
1257638	Salaya	Salaya	Devbhumi Dwarka	Devbhumi Dwarka	Gujarat	गुजरात	22.3104	69.6038	33246
13157054	Salvav	Salvav	Valsad	Valsad	Gujarat	गुजरात	20.4086	72.9218	5486
1257486	Sanand	Sanand	Ahmadabad	Ahmadabad	Gujarat	गुजरात	22.9923	72.3818	95890
13157050	Sanjali	Sanjali	Bharuch	Bharuch	Gujarat	गुजरात	21.5483	72.9903	5344
13157118	Sanjan	Sanjan	Valsad	Valsad	Gujarat	गुजरात	20.1916	72.8183	15544
1257385	Sanjeli	Sanjeli	Dohad	Dohad	Gujarat	गुजरात	23.0584	73.9702	7448
1257366	Sankheda	Sankheda	Chhotaudepur	Chhotaudepur	Gujarat	गुजरात	22.1702	73.5782	12077
12501480	Santrampur	Santrampur	Mahisagar	Mahisagar	Gujarat	गुजरात	23.1902	73.8953	19465
13157122	Sarangpore	Sarangpore	Bharuch	Bharuch	Gujarat	गुजरात	21.6359	73.0475	16671
13157031	Sarigam INA	Sarigam INA	Valsad	Valsad	Gujarat	गुजरात	20.2885	72.8503	19903
1257149	Sarkhej	Sarkhej	Ahmadabad	Ahmadabad	Gujarat	गुजरात	22.9830	72.5020	30341
1257043	Sathamba	Sathamba	Arvalli	Arvalli	Gujarat	गुजरात	23.1705	73.3283	7213
11184442	Savarkundla	Savarkundla	Amreli	Amreli	Gujarat	गुजरात	21.3373	71.3035	78354
13157112	Savgadh	Savgadh	Sabarkantha	Sabarkantha	Gujarat	गुजरात	23.6165	72.9496	13841
1256955	Savli	Savli	Vadodara	Vadodara	Gujarat	गुजरात	22.5619	73.2232	18467
13100431	Sayan	सायन	Surat	Surat	Gujarat	गुजरात	21.3198	72.8817	15324
1256929	Sayla	Sayla	Surendranagar	Surendranagar	Gujarat	गुजरात	22.5493	71.4832	15376
13157067	Selamba	Selamba	Narmada	Narmada	Gujarat	गुजरात	21.5179	73.8215	6717
1256719	Shahpur	Shahpur	Rajkot	Rajkot	Gujarat	गुजरात	22.1561	70.7707	12867
13157109	Shaktinagar	Shaktinagar	Devbhumi Dwarka	Devbhumi Dwarka	Gujarat	गुजरात	22.1996	69.6591	13463
1256616	Shehera	Shehera	Panch Mahals	Panch Mahals	Gujarat	गुजरात	22.9508	73.6312	19175
13157059	Sherpura	Sherpura	Bharuch	Bharuch	Gujarat	गुजरात	21.7143	72.9717	5748
1256450	Shivrajpur	Shivrajpur	Panch Mahals	Panch Mahals	Gujarat	गुजरात	22.4232	73.6086	6705
1256382	Siddhapur	Siddhapur	Patan	Patan	Gujarat	गुजरात	23.9178	72.3721	61867
13157095	Sidsar	Sidsar	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.7189	72.1112	11795
1256343	Sihor	सिहोर	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.7113	71.9618	54547
1256333	Sikka	Sikka	Jamnagar	Jamnagar	Gujarat	गुजरात	22.4322	69.8416	28814
13157102	Singarva	Singarva	Ahmadabad	Ahmadabad	Gujarat	गुजरात	23.0229	72.6974	12547
1256117	Sinor	Sinor	Vadodara	Vadodara	Gujarat	गुजरात	21.9112	73.3397	11267
1255858	Sojitra	Sojitra	Anand	Anand	Gujarat	गुजरात	22.5388	72.7198	19403
13157129	Solsumba	Solsumba	Valsad	Valsad	Gujarat	गुजरात	20.1575	72.7891	18796
1255762	Songadh	Songadh	Tapi	Tapi	Gujarat	गुजरात	21.1697	73.5636	26515
13157108	Sukhpar	Sukhpar	Kutch	Kutch	Gujarat	गुजरात	23.2163	69.6091	13303
1255364	Surat	सुरत	Surat	Surat	Gujarat	गुजरात	21.1959	72.8302	4591246
1255349	Surendranagar	Surendranagar	Surendranagar	Surendranagar	Gujarat	गुजरात	22.7271	71.6486	179628
1255290	Sutrapara	Sutrapara	Gir Somnath	Gir Somnath	Gujarat	गुजरात	20.8435	70.4832	26132
1255175	Talaja	Talaja	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.3527	72.0352	29948
12518919	Talala	Talala	Gir Somnath	Gir Somnath	Gujarat	गुजरात	21.0547	70.5290	21060
11184400	Talod	Talod	Sabarkantha	Sabarkantha	Gujarat	गुजरात	23.3514	72.9500	18298
1254972	Tankara	Tankara	Morbi	Morbi	Gujarat	गुजरात	22.6562	70.7494	10175
13157137	Tarsadi	Tarsadi	Surat	Surat	Gujarat	गुजरात	21.4700	72.9521	29305
1254675	Than	Than	Surendranagar	Surendranagar	Gujarat	गुजरात	22.5742	71.1994	42508
1254640	Thara	Thara	Banas Kantha	Banas Kantha	Gujarat	गुजरात	23.9734	71.8192	18060
1254638	Tharad	Tharad	Banas Kantha	Banas Kantha	Gujarat	गुजरात	24.3960	71.6258	27954
1254624	Thasra	Thasra	Kheda	Kheda	Gujarat	गुजरात	22.7983	73.2117	18337
13157121	Trajpar	Trajpar	Morbi	Morbi	Gujarat	गुजरात	22.8157	70.8665	16637
8477292	Ukal	Ukal	Tapi	Tapi	Gujarat	गुजरात	21.2374	73.5779	7453
1253869	Umargam	Umargam	Valsad	Valsad	Gujarat	गुजरात	20.1972	72.7503	27859
13157071	Umbergaon INA	Umbergaon INA	Valsad	Valsad	Gujarat	गुजरात	20.1691	72.7750	6976
1253815	Umrala	Umrala	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.8435	71.8030	11874
1253805	Umreth	Umreth	Anand	Anand	Gujarat	गुजरात	22.6988	73.1156	33762
1253786	Un	Un	Banas Kantha	Banas Kantha	Gujarat	गुजरात	23.8875	71.7698	30671
1253783	Una	Una	Gir Somnath	Gir Somnath	Gujarat	गुजरात	20.8232	71.0379	58528
13157125	Undera	Undera	Vadodara	Vadodara	Gujarat	गुजरात	22.3483	73.1331	16902
1253750	Unjha	Unjha	Mahesana	Mahesana	Gujarat	गुजरात	23.8037	72.3910	57108
1253736	Upleta	Upleta	Rajkot	Rajkot	Gujarat	गुजरात	21.7401	70.2826	58775
1253640	Utran	Utran	Surat	Surat	Gujarat	गुजरात	21.2333	72.8667	14855
1253599	Vadali	Vadali	Sabarkantha	Sabarkantha	Gujarat	गुजरात	23.9423	73.0378	20646
1253591	Vadasinor	Vadasinor	Mahisagar	Mahisagar	Gujarat	गुजरात	22.9568	73.3350	39330
1253577	Vadnagar	Vadnagar	Mahesana	Mahesana	Gujarat	गुजरात	23.7859	72.6389	27790
1253573	Vadodara	वड़ोदरा	Vadodara	Vadodara	Gujarat	गुजरात	22.2994	73.2081	1822221
1253559	Vaghodia	Vaghodia	Vadodara	Vadodara	Gujarat	गुजरात	22.3051	73.4002	16604
1253512	Valabhipur	Valabhipur	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.8887	71.8794	18663
1253482	Vallabh Vidyanagar	Vallabh Vidyanagar	Anand	Anand	Gujarat	गुजरात	22.5333	72.9000	32581
1253468	Valsad	Valsad	Valsad	Valsad	Gujarat	गुजरात	20.6101	72.9343	139764
1253425	Vansada	Vansada	Navsari	Navsari	Gujarat	गुजरात	20.7582	73.3639	14072
1253422	Vanthli	Vanthli	Junagadh	Junagadh	Gujarat	गुजरात	21.4774	70.3311	14554
7279741	Vapi	वापि	Valsad	Valsad	Gujarat	गुजरात	20.3717	72.9049	163630
13157138	Vapi INA	Vapi INA	Valsad	Valsad	Gujarat	गुजरात	20.3601	72.9311	34162
13157082	Vareli	Vareli	Surat	Surat	Gujarat	गुजरात	21.1773	72.9511	9033
1253381	Vartej	Vartej	Bhavnagar	Bhavnagar	Gujarat	गुजरात	21.7395	72.0655	11354
1253374	Vaso	Vaso	Kheda	Kheda	Gujarat	गुजरात	22.6608	72.7552	15934
1253347	Vav	Vav	Banas Kantha	Banas Kantha	Gujarat	गुजरात	24.3646	71.5120	12034
13157083	Vavdi Bujarg	Vavdi Bujarg	Panch Mahals	Panch Mahals	Gujarat	गुजरात	22.7753	73.6421	9107
13157104	Vavol	Vavol	Gandhinagar	Gandhinagar	Gujarat	गुजरात	23.2252	72.6209	12628
1253315	Vejalpur	Vejalpur	Panch Mahals	Panch Mahals	Gujarat	गुजरात	22.6902	73.5630	121610
1253237	Veraval	Veraval	Gir Somnath	Gir Somnath	Gujarat	गुजरात	20.9077	70.3679	171121
13157141	Vijalpor	Vijalpor	Navsari	Navsari	Gujarat	गुजरात	20.9221	72.9095	81245
1253193	Vijapur	Vijapur	Mahesana	Mahesana	Gujarat	गुजरात	23.5623	72.7485	35118
1253190	Vijayanagar	Vijayanagar	Sabarkantha	Sabarkantha	Gujarat	गुजरात	23.9975	73.2855	6078
1253162	Vinchia	Vinchia	Rajkot	Rajkot	Gujarat	गुजरात	22.2103	71.3797	12355
1253143	Viramgam	Viramgam	Ahmadabad	Ahmadabad	Gujarat	गुजरात	23.1256	72.0501	55821
1253115	Virpur	Virpur	Mahisagar	Mahisagar	Gujarat	गुजरात	23.1892	73.4799	10238
1253105	Visavadar	Visavadar	Junagadh	Junagadh	Gujarat	गुजरात	21.3395	70.7497	19515
1253095	Visnagar	Visnagar	Mahesana	Mahesana	Gujarat	गुजरात	23.6986	72.5521	76753
13157048	Vithal Udyognagar INA	Vithal Udyognagar INA	Anand	Anand	Gujarat	गुजरात	22.5340	72.9254	5035
1253074	Vyara	Vyara	Tapi	Tapi	Gujarat	गुजरात	21.1108	73.3936	39789
1253024	Waghai	Waghai	The Dangs	The Dangs	Gujarat	गुजरात	20.7705	73.5007	6715
1252958	Wankaner	Wankaner	Morbi	Morbi	Gujarat	गुजरात	22.6120	70.9438	47814
7646705	Adampur	Adampur	Hisar	हिसार	Haryana	हरियाणा	29.2803	75.4682	25531
9915841	Akaira	Akaira	Rewari District	Rewari District	Haryana	हरियाणा	28.2310	76.8508	7110
1278860	Ambala	Ambala	Ambala	Ambala	Haryana	हरियाणा	30.3610	76.7978	195153
13157160	Ambala Sadar	Ambala Sadar	Ambala	Ambala	Haryana	हरियाणा	30.3354	76.8627	104974
10697139	Asan Khurd	Asan Khurd	Panipat	Panipat	Haryana	हरियाणा	29.4045	76.8732	6873
1278320	Asandh	Asandh	Karnal	Karnal	Haryana	हरियाणा	29.5212	76.6055	27125
1278223	Ateli Mandi	Ateli Mandi	Mahendragarh	Mahendragarh	Haryana	हरियाणा	28.1008	76.2598	7619
10436834	Bablai	Bablai	Ambala	Ambala	Haryana	हरियाणा	30.3573	76.8790	26412
10261443	Badh Malak	Badh Malak	Sonipat	Sonipat	Haryana	हरियाणा	28.9198	77.0958	6938
1277955	Badshahpur	Badshahpur	Gurugram district	Gurugram district	Haryana	हरियाणा	28.3932	77.0492	15593
10746539	Baghaula	Baghaula	Palwal	Palwal	Haryana	हरियाणा	28.2088	77.3079	5413
1277835	Bahadurgarh	बहादुरगढ	Jhajjar	Jhajjar	Haryana	हरियाणा	28.6929	76.9356	170767
1254000	Bara Uchana	Bara Uchana	Jind	Jind	Haryana	हरियाणा	29.4675	76.1780	16815
10152760	Barara	Barara	Ambala	Ambala	Haryana	हरियाणा	30.2146	77.0403	21545
10166437	Barhi Majra	Barhi Majra	Yamunanagar	Yamunanagar	Haryana	हरियाणा	30.1141	77.3055	9188
1276815	Barwala	Barwala	Hisar	हिसार	Haryana	हरियाणा	29.3675	75.9081	43384
1276666	Bawal	Bawal	Rewari District	Rewari District	Haryana	हरियाणा	28.0718	76.5831	16776
1276660	Bawani Khera	Bawani Khera	Bhiwani	Bhiwani	Haryana	हरियाणा	28.9492	76.0311	20289
10261380	Bayanpur	Bayanpur	Sonipat	Sonipat	Haryana	हरियाणा	28.9633	77.0081	5406
1276437	Beri Khas	बेरि	Jhajjar	Jhajjar	Haryana	हरियाणा	28.7015	76.5771	16727
10318603	Bhakli	Bhakli	Rewari District	Rewari District	Haryana	हरियाणा	28.4165	76.4754	9970
1275899	Bhiwani	Bhiwani	Bhiwani	Bhiwani	Haryana	हरियाणा	28.7930	76.1397	196057
1275793	Bhundsi	Bhundsi	Gurugram district	Gurugram district	Haryana	हरियाणा	28.3505	77.0614	17410
13157149	Bhuran	Bhuran	Jind	Jind	Haryana	हरियाणा	29.3531	76.5080	5603
1275633	Bilaspur	Bilaspur	Yamunanagar	Yamunanagar	Haryana	हरियाणा	30.3045	77.3042	11733
1275053	Buriya	Buriya	Yamunanagar	Yamunanagar	Haryana	हरियाणा	30.1591	77.3581	10903
6989858	Chandiman	Chandiman	Panchkula	Panchkula	Haryana	हरियाणा	30.7317	76.8988	9051
1274571	Charkhi Dadri	Charkhi Dadri	Charki Dadri	Charki Dadri	Haryana	हरियाणा	28.5917	76.2716	56337
1274380	Chhachhrauli	Chhachhrauli	Yamunanagar	Yamunanagar	Haryana	हरियाणा	30.2449	77.3603	10751
1274252	Chika	Chika	Kaithal	Kaithal	Haryana	हरियाणा	30.0489	76.3430	38952
1273745	Dabwali	Dabwali	Sirsa	Sirsa	Haryana	हरियाणा	29.9491	74.7383	62113
1272822	Dharuhera	Dharuhera	Rewari District	Rewari District	Haryana	हरियाणा	28.2055	76.7969	30344
10168209	Doha	Doha	Nuh	Nuh	Haryana	हरियाणा	27.6783	76.9361	7642
1272061	Ellenabad	Ellenabad	Sirsa	Sirsa	Haryana	हरियाणा	29.4528	74.6612	37680
13157154	Farakhpur	Farakhpur	Yamunanagar	Yamunanagar	Haryana	हरियाणा	30.1331	77.2430	9569
1271951	Faridabad	फरीदाबाद	Faridabad District	Faridabad District	Haryana	हरियाणा	28.4112	77.3132	1414050
1271939	Farrukhnagar	फर्रुखनगर	Gurugram district	Gurugram district	Haryana	हरियाणा	28.4474	76.8239	13513
1271934	Fatehabad	Fatehabad	Fatehabad District	Fatehabad District	Haryana	हरियाणा	29.5153	75.4555	70777
1271881	Firozpur Jhirka	Firozpur Jhirka	Nuh	Nuh	Haryana	हरियाणा	27.7885	76.9450	24750
8629543	Ganaur	Ganaur	Sonipat	Sonipat	Haryana	हरियाणा	29.1302	77.0183	35603
9977407	Ganguwa	Ganguwa	Hisar	हिसार	Haryana	हरियाणा	29.1134	75.6958	25847
1271549	Garhi Harsaru	Garhi Harsaru	Gurugram district	Gurugram district	Haryana	हरियाणा	28.4452	76.9395	7894
1271363	Gharaunda	घरौंडा	Karnal	Karnal	Haryana	हरियाणा	29.5369	76.9714	37816
13157151	Ghatal Mahaniawas	Ghatal Mahaniawas	Rewari District	Rewari District	Haryana	हरियाणा	28.2212	76.8405	6005
1271079	Gohana	Gohana	Sonipat	Sonipat	Haryana	हरियाणा	29.1378	76.7025	65708
1270926	Gorakhpur	Gorakhpur	Fatehabad District	Fatehabad District	Haryana	हरियाणा	29.4477	75.6721	13068
1270642	Gurugram	गुडगांव	Gurugram district	Gurugram district	Haryana	हरियाणा	28.4601	77.0263	886519
1270417	Hansi	Hansi	Hisar	हिसार	Haryana	हरियाणा	29.1024	75.9625	86770
1270252	Hasanpur	Hasanpur	Palwal	Palwal	Haryana	हरियाणा	27.9694	77.4954	11569
1270233	Hat	Hat	Jind	Jind	Haryana	हरियाणा	29.3318	76.6150	7354
1270181	Hattin	Hattin	Palwal	Palwal	Haryana	हरियाणा	28.0423	77.2405	14421
9915333	Heli Mandi	Heli Mandi	Gurugram district	Gurugram district	Haryana	हरियाणा	28.3449	76.7569	20906
1270022	Hisar	हिसार	Hisar	हिसार	Haryana	हरियाणा	29.1539	75.7229	307024
1270000	Hodal	होडल	Palwal	Palwal	Haryana	हरियाणा	27.8920	77.3674	50143
9977596	Inda Chhoi	Inda Chhoi	Fatehabad District	Fatehabad District	Haryana	हरियाणा	29.6404	75.7904	7000
1269731	Indri	इन्द्री	Karnal	Karnal	Haryana	हरियाणा	29.8800	77.0597	17487
1269663	Ismailabad	Ismailabad	Kurukshetra	Kurukshetra	Haryana	हरियाणा	30.1172	76.6690	13726
1269605	Jagadhri	Jagadhri	Yamunanagar	Yamunanagar	Haryana	हरियाणा	30.1672	77.3037	124894""",
        """10265191	Jaitpur	Jaitpur	Haryana	हरियाणा	Haryana	हरियाणा	28.5065	77.3298	59330
1269470	Jakhal	Jakhal	Fatehabad District	Fatehabad District	Haryana	हरियाणा	29.7963	75.8239	7411
10436954	Jandli	Jandli	Ambala	Ambala	Haryana	हरियाणा	30.3571	76.7964	14397
1269042	Jhajjar	झज्जर	Jhajjar	Jhajjar	Haryana	हरियाणा	28.6063	76.6565	48424
13157152	Jhakal Mandi	Jhakal Mandi	Fatehabad District	Fatehabad District	Haryana	हरियाणा	29.8076	75.8248	7788
1268907	Jind	Jind	Jind	Jind	Haryana	हरियाणा	29.3158	76.3150	167592
1442251	Kabri	Kabri	Panipat	Panipat	Haryana	हरियाणा	29.4278	76.9397	7049
1442246	Kachrauli	Kachrauli	Panipat	Panipat	Haryana	हरियाणा	29.4584	76.9486	5400
1268593	Kaithal	कैथल	Kaithal	Kaithal	Haryana	हरियाणा	29.8015	76.3996	144915
1268476	Kalanaur	Kalanaur	Rohtak	Rohtak	Haryana	हरियाणा	28.8282	76.3955	23319
1268469	Kalanwali	Kalanwali	Sirsa	Sirsa	Haryana	हरियाणा	29.8357	74.9717	27355
1268501	Kalayat	Kalayat	Kaithal	Kaithal	Haryana	हरियाणा	29.6766	76.2556	18660
1268398	Kanina Khas	Kanina Khas	Mahendragarh	Mahendragarh	Haryana	हरियाणा	28.3309	76.3110	12989
10166426	Kansapur	Kansapur	Yamunanagar	Yamunanagar	Haryana	हरियाणा	30.1455	77.2663	18909
10436748	Kanwala	Kanwala	Ambala	Ambala	Haryana	हरियाणा	30.3478	76.7945	5024
10436800	Kardhan	Kardhan	Ambala	Ambala	Haryana	हरियाणा	30.3177	76.8660	18662
1267708	Karnal	Karnal	Karnal	Karnal	Haryana	हरियाणा	29.6920	76.9845	302140
1266891	Kharkhauda	Kharkhauda	Sonipat	Sonipat	Haryana	हरियाणा	28.8787	76.9107	25051
1442266	Kheri Nangal	Kheri Nangal	Panipat	Panipat	Haryana	हरियाणा	29.3544	76.9774	18195
1436767	Kheri Sampla	Kheri Sampla	Rohtak	Rohtak	Haryana	हरियाणा	28.7781	76.7756	10891
9915907	Khori Kalan	Khori Kalan	Nuh	Nuh	Haryana	हरियाणा	28.2152	76.8815	6007
10261433	Kundli	Kundli	Sonipat	Sonipat	Haryana	हरियाणा	28.8691	77.1206	21633
9914991	Ladrawan	Ladrawan	Jhajjar	Jhajjar	Haryana	हरियाणा	28.7866	76.9365	6905
1265323	Ladwa	Ladwa	Kurukshetra	Kurukshetra	Haryana	हरियाणा	29.9935	77.0456	28887
1264829	Loharu	Loharu	Bhiwani	Bhiwani	Haryana	हरियाणा	28.4299	75.8078	13937
1264455	Maham	Maham	Rohtak	Rohtak	Haryana	हरियाणा	28.9691	76.2950	20484
1264395	Mahendragarh	Mahendragarh	Mahendragarh	Mahendragarh	Haryana	हरियाणा	28.2693	76.1525	29128
13157153	Maheshari	Maheshari	Rewari District	Rewari District	Haryana	हरियाणा	28.2145	76.8218	9180
1263859	Mandi Dabwali	Mandi Dabwali	Sirsa	Sirsa	Haryana	हरियाणा	29.9663	74.7002	52873
9915464	Manesar	Manesar	Gurugram district	Gurugram district	Haryana	हरियाणा	28.3531	76.9404	23448
1263975	Manethi	Manethi	Rewari District	Rewari District	Haryana	हरियाणा	28.1582	76.3890	5070
1263714	Mani Majra	Mani Majra	Haryana	हरियाणा	Haryana	हरियाणा	30.7140	76.8382	15489
10313824	Mayar	Mayar	Hisar	हिसार	Haryana	हरियाणा	29.1046	75.8639	6039
1262369	Mustafabad	Mustafabad	Yamunanagar	Yamunanagar	Haryana	हरियाणा	30.2022	77.1487	9042
1262201	Nagina	Nagina	Nuh	Nuh	Haryana	हरियाणा	27.9172	76.9821	11417
1274518	Nangal Chaudhri	Nangal Chaudhri	Mahendragarh	Mahendragarh	Haryana	हरियाणा	27.8927	76.1121	8538
10436804	Nanhera	Nanhera	Ambala	Ambala	Haryana	हरियाणा	30.3192	76.8480	6035
1261828	Naraingarh	नारायणगढ़	Ambala	Ambala	Haryana	हरियाणा	30.4780	77.1280	22832
1261772	Narnaul	नर्नौल	Mahendragarh	Mahendragarh	Haryana	हरियाणा	28.0444	76.1083	74581
1261771	Narnaund	Narnaund	Hisar	हिसार	Haryana	हरियाणा	29.2205	76.1428	17242
1261739	Narwana	Narwana	Jind	Jind	Haryana	हरियाणा	29.5990	76.1193	62090
1261382	Nilokheri	Nilokheri	Karnal	Karnal	Haryana	हरियाणा	29.8367	76.9319	17938
1261279	Nisang	Nisang	Karnal	Karnal	Haryana	हरियाणा	29.6923	76.7546	17438
1261145	Nuh	Nuh	Nuh	Nuh	Haryana	हरियाणा	28.1030	77.0014	16260
1260637	Palwal	पलवल	Palwal	Palwal	Haryana	हरियाणा	28.1447	77.3255	131926
13157156	Palwal Rural	Palwal Rural	Palwal	Palwal	Haryana	हरियाणा	28.1456	77.3513	23072
6690108	Panchkula	पंचकुला	Panchkula	Panchkula	Haryana	हरियाणा	30.6946	76.8504	211355
1260476	Panipat	Panipat	Panipat	Panipat	Haryana	हरियाणा	29.3875	76.9682	295970
13157158	Panipat Taraf Ansar	Panipat Taraf Ansar	Panipat	Panipat	Haryana	हरियाणा	29.4122	76.9547	42877
13157159	Panipat Taraf Makhdum Zadgan	Panipat Taraf Makhdum Zadgan	Panipat	Panipat	Haryana	हरियाणा	29.4161	76.9883	67998
13157157	Panipat Taraf Rajputan	Panipat Taraf Rajputan	Panipat	Panipat	Haryana	हरियाणा	29.3609	76.9426	28803
1260156	Pataudi	पटौदी	Gurugram district	Gurugram district	Haryana	हरियाणा	28.3255	76.7786	20418
1259939	Pehowa	पिहोवा	Kurukshetra	Kurukshetra	Haryana	हरियाणा	29.9790	76.5825	39101
1259644	Pingawan	Pingawan	Nuh	Nuh	Haryana	हरियाणा	27.8959	77.1022	12612
1259630	Pinjaur	Pinjaur	Panchkula	Panchkula	Haryana	हरियाणा	30.7987	76.9182	35912
1259244	Punahana	Punahana	Nuh	Nuh	Haryana	हरियाणा	27.8637	77.2043	24734
1259231	Pundri	Pundri	Kaithal	Kaithal	Haryana	हरियाणा	29.7610	76.5603	33484
1259075	Radaur	रादौर	Yamunanagar	Yamunanagar	Haryana	हरियाणा	30.0271	77.1518	13690
1258966	Raipur Rani	Raipur Rani	Panchkula	Panchkula	Haryana	हरियाणा	30.5856	77.0218	9028
9913495	Rampura	Rampura	Rewari District	Rewari District	Haryana	हरियाणा	28.1903	76.6015	5954
1258477	Rania	Rania	Sirsa	Sirsa	Haryana	हरियाणा	29.5245	74.8369	25123
1258347	Ratia	Ratia	Fatehabad District	Fatehabad District	Haryana	हरियाणा	29.6903	75.5769	37152
1258178	Rewari	Rewari	Rewari District	Rewari District	Haryana	हरियाणा	28.1990	76.6183	143021
1258076	Rohtak	रोहतक	Rohtak	Rohtak	Haryana	हरियाणा	28.8945	76.5892	374292
1257879	Sadhaura	Sadhaura	Yamunanagar	Yamunanagar	Haryana	हरियाणा	30.3854	77.2220	14818
1257855	Safidon	Safidon	Jind	Jind	Haryana	हरियाणा	29.4060	76.6704	34728
1257817	Saha	Saha	Ambala	Ambala	Haryana	हरियाणा	30.3119	76.9771	8100
13157150	Salamba	Salamba	Nuh	Nuh	Haryana	हरियाणा	28.1147	77.0464	5727
1257566	Samalkha	Samalkha	Panipat	Panipat	Haryana	हरियाणा	29.2355	77.0127	39710
1257508	Sampla	Sampla	Rohtak	Rohtak	Haryana	हरियाणा	28.7772	76.7716	20563
10313772	Satraud Kalan	Satraud Kalan	Hisar	हिसार	Haryana	हरियाणा	29.1029	75.8147	11932
10313770	Satraud Khurd	Satraud Khurd	Hisar	हिसार	Haryana	हरियाणा	29.1309	75.7878	5568
13157155	Satrod Khas	Satrod Khas	Hisar	हिसार	Haryana	हरियाणा	29.1308	75.7917	10932
1268785	Shadipur Julana	Shadipur Julana	Jind	Jind	Haryana	हरियाणा	29.1237	76.4052	18755
1256752	Shahabad	Shahabad	Kurukshetra	Kurukshetra	Haryana	हरियाणा	30.1678	76.8705	42607
1442213	Sikandarpur	Sikandarpur	Panipat	Panipat	Haryana	हरियाणा	29.4151	76.9342	8894
1256052	Sirsa	सिरसा	Sirsa	Sirsa	Haryana	हरियाणा	29.5349	75.0290	182534
10166427	Sisauli	Sisauli	Yamunanagar	Yamunanagar	Haryana	हरियाणा	30.1430	77.2596	22479
1256773	Siwani	Siwani	Bhiwani	Bhiwani	Haryana	हरियाणा	28.9091	75.6147	19143
1255870	Sohna	सोहना	Gurugram district	Gurugram district	Haryana	हरियाणा	28.2474	77.0654	36552
1255744	Sonipat	Sonipat	Sonipat	Sonipat	Haryana	हरियाणा	28.9948	77.0194	289333
9909450	Sunari Kalan	Sunari Kalan	Rohtak	Rohtak	Haryana	हरियाणा	28.8610	76.5690	7506
1254948	Taoru	Taoru	Nuh	Nuh	Haryana	हरियाणा	28.2117	76.9498	22599
1254657	Thanesar	Thanesar	Kurukshetra	Kurukshetra	Haryana	हरियाणा	29.9732	76.8321	155152
10265937	Tilpat	Tilpat	Faridabad District	Faridabad District	Haryana	हरियाणा	28.4651	77.3328	20514
1254413	Tirawari	Tirawari	Karnal	Karnal	Haryana	हरियाणा	29.8015	76.9283	25944
1254274	Tohana	Tohana	Fatehabad District	Fatehabad District	Haryana	हरियाणा	29.7133	75.9044	63871
1254214	Tosham	Tosham	Bhiwani	Bhiwani	Haryana	हरियाणा	28.8699	75.9165	15559
10436837	Tundla	Tundla	Ambala	Ambala	Haryana	हरियाणा	30.3804	76.8566	5658
10549556	Ugrakheri	Ugrakheri	Panipat	Panipat	Haryana	हरियाणा	29.3780	77.0093	24440
1253901	Uklana	Uklana	Hisar	हिसार	Haryana	हरियाणा	29.5112	75.8782	13219
1436717	Uncha Sawana	Uncha Sawana	Karnal	Karnal	Haryana	हरियाणा	29.6208	76.9994	8922
1252797	Yamuna Nagar	Yamuna Nagar	Yamunanagar	Yamunanagar	Haryana	हरियाणा	30.1280	77.2837	217071
7279742	Baddi	Baddi	Solan	Solan	Himachal Pradesh	Himachal Pradesh	30.9578	76.7914	29911
1275631	Bilaspur	Bilaspur	Bilaspur	Bilaspur	Himachal Pradesh	Himachal Pradesh	31.3303	76.7566	14037
1274848	Chamba	चंबा	Chamba	Chamba	Himachal Pradesh	Himachal Pradesh	32.5553	76.1265	21502
1273648	Dalhousie	डलहौजी	Chamba	Chamba	Himachal Pradesh	Himachal Pradesh	32.5522	75.9466	7601
1272832	Dharamsala	धरमशाला	Kangra	Kangra	Himachal Pradesh	Himachal Pradesh	32.2201	76.3201	30764
1271393	Ghumarwin	Ghumarwin	Bilaspur	Bilaspur	Himachal Pradesh	Himachal Pradesh	31.4417	76.7151	7899
1270454	Hamirpur	Hamirpur	Hamirpur	Hamirpur	Himachal Pradesh	Himachal Pradesh	31.6841	76.5251	19280
1269119	Jawala Mukhi	Jawala Mukhi	Kangra	Kangra	Himachal Pradesh	Himachal Pradesh	31.8746	76.3201	5361
1268849	Jogindarnagar	Jogindarnagar	Mandi	Mandi	Himachal Pradesh	Himachal Pradesh	31.9873	76.7891	5335
1268381	Kalka	कालका	Himachal Pradesh	Himachal Pradesh	Himachal Pradesh	Himachal Pradesh	30.8398	76.9407	34134
1268084	Kangra	Kangra	Kangra	Kangra	Himachal Pradesh	Himachal Pradesh	32.0913	76.2627	9528
1267605	Kasauli	कसौली	Solan	Solan	Himachal Pradesh	Himachal Pradesh	30.8986	76.9659	5215
1265709	Kulu	कुलु	Kulu	Kulu	Himachal Pradesh	Himachal Pradesh	31.9583	77.1082	19831
1265376	Kyelang	Kyelang	Lahul and Spiti	Lahul and Spiti	Himachal Pradesh	Himachal Pradesh	32.5717	77.0245	14182
1263967	Manali	Manali	Kulu	Kulu	Himachal Pradesh	Himachal Pradesh	32.2574	77.1748	8096
1263862	Mandi	मंडी	Mandi	Mandi	Himachal Pradesh	Himachal Pradesh	31.7119	76.9327	28217
1264627	Mcleodganj	Mcleodganj	Kangra	Kangra	Himachal Pradesh	Himachal Pradesh	32.2396	76.3255	11000
13353347	Mehatpur Basdehra	Mehatpur Basdehra	Una	Una	Himachal Pradesh	Himachal Pradesh	31.4071	76.3423	9218
1262162	Nagrota	Nagrota	Kangra	Kangra	Himachal Pradesh	Himachal Pradesh	32.0571	76.0914	6125
1266855	Nagrota Bagwan	Nagrota Bagwan	Kangra	Kangra	Himachal Pradesh	Himachal Pradesh	32.1072	76.3766	5900
1262151	Nahan	Nahan	Sirmaur	Sirmaur	Himachal Pradesh	Himachal Pradesh	30.5603	77.2943	28899
1262083	Nalagarh	Nalagarh	Solan	Solan	Himachal Pradesh	Himachal Pradesh	31.0417	76.7228	10708
1261121	Nurpur	Nurpur	Kangra	Kangra	Himachal Pradesh	Himachal Pradesh	32.3015	75.8848	9807
1260421	Paonta Sahib	Paonta Sahib	Sirmaur	Sirmaur	Himachal Pradesh	Himachal Pradesh	30.4367	77.6246	25183
7279750	Parwanoo	परवाणू	Solan	Solan	Himachal Pradesh	Himachal Pradesh	30.8372	76.9614	8758
1258596	Rampur	Rampur	Shimla	Shimla	Himachal Pradesh	Himachal Pradesh	31.4494	77.6309	6206
1258078	Rohru	रोहड़ू	Shimla	Shimla	Himachal Pradesh	Himachal Pradesh	31.2027	77.7548	8160
1257919	Sabathu	Sabathu	Solan	Solan	Himachal Pradesh	Himachal Pradesh	30.9749	76.9914	6691
1257326	Santokhgarh	Santokhgarh	Una	Una	Himachal Pradesh	Himachal Pradesh	31.3520	76.3178	9363
10859990	Shamshi	Shamshi	Kulu	Kulu	Himachal Pradesh	Himachal Pradesh	31.8664	77.1472	8870
1256237	Shimla	शिमला	Shimla	Shimla	Himachal Pradesh	Himachal Pradesh	31.1044	77.1666	173503
1255850	Solan	Solan	Solan	Solan	Himachal Pradesh	Himachal Pradesh	30.9091	77.1087	40283
1255434	Sundarnagar	Sundarnagar	Mandi	Mandi	Himachal Pradesh	Himachal Pradesh	31.5352	76.9050	25338
1254415	Tira Sujanpur	Tira Sujanpur	Hamirpur	Hamirpur	Himachal Pradesh	Himachal Pradesh	31.8336	76.5054	7943
1253782	Una	Una	Una	Una	Himachal Pradesh	Himachal Pradesh	31.4649	76.2691	18722
1252714	Yol	योल	Kangra	Kangra	Himachal Pradesh	Himachal Pradesh	32.1642	76.1962	11314
13353348	Yol Cantonment	Yol Cantonment	Kangra	Kangra	Himachal Pradesh	Himachal Pradesh	32.1845	76.3816	12028
12524521	Abbaspur	Abbaspur	Punch	Punch	Jammu and Kashmir	Jammu and Kashmir	33.8174	73.9757	10208
1279383	Achhibal	Achhibal	Anantnag	Anantnag	Jammu and Kashmir	Jammu and Kashmir	33.6841	75.2184	17556
1279192	Aish Maqam	Aish Maqam	Anantnag	Anantnag	Jammu and Kashmir	Jammu and Kashmir	33.8650	75.2837	6519
1279126	Akhnur	Akhnur	Jammu	Jammu	Jammu and Kashmir	Jammu and Kashmir	32.8955	74.7349	20756
1278667	Anantnag	अनंतनाग	Anantnag	Anantnag	Jammu and Kashmir	Jammu and Kashmir	33.7307	75.1542	150592
13353369	Arwani	Arwani	Anantnag	Anantnag	Jammu and Kashmir	Jammu and Kashmir	33.7823	75.0674	11815
13353356	Ashmuji Khalsa	Ashmuji Khalsa	Kulgam	Kulgam	Jammu and Kashmir	Jammu and Kashmir	33.6713	75.0727	5567
1278103	Awantipur	Awantipur	Pulwama	Pulwama	Jammu and Kashmir	Jammu and Kashmir	33.9198	75.0152	12647
1429898	Badamibagh	Badamibagh	Srinagar	Srinagar	Jammu and Kashmir	Jammu and Kashmir	34.0738	74.8528	22214
1277997	Badgam	Badgam	Badgam	Badgam	Jammu and Kashmir	Jammu and Kashmir	34.0152	74.7207	15338
1277358	Bandipura	Bandipura	Bandipore	Bandipore	Jammu and Kashmir	Jammu and Kashmir	34.4173	74.6431	37081
1277085	Baramula	Baramula	Baramula	Baramula	Jammu and Kashmir	Jammu and Kashmir	34.2090	74.3428	77276
13353355	Bashohli	Bashohli	Kathua	Kathua	Jammu and Kashmir	Jammu and Kashmir	32.4997	75.8156	5433
12519445	Beerwah	Beerwah	Badgam	Badgam	Jammu and Kashmir	Jammu and Kashmir	34.0124	74.5956	8192
1276358	Bhadarwah	Bhadarwah	Doda	Doda	Jammu and Kashmir	Jammu and Kashmir	32.9794	75.7172	13429
13353358	Bhore	Bhore	Jammu	Jammu	Jammu and Kashmir	Jammu and Kashmir	32.6668	74.8292	6360
1433078	Bhulwal	Bhulwal	Jammu	Jammu	Jammu and Kashmir	Jammu and Kashmir	32.8371	74.8193	14174
1275692	Bijbehara	बिजबिहारा	Anantnag	Anantnag	Jammu and Kashmir	Jammu and Kashmir	33.7938	75.1070	24590
1439894	Birpur	Birpur	Samba	Samba	Jammu and Kashmir	Jammu and Kashmir	32.6617	74.9518	7177
1275466	Bishnah	Bishnah	Jammu	Jammu	Jammu and Kashmir	Jammu and Kashmir	32.6106	74.8556	11645""",
        """1439850	Brahmanan di Bari	Brahmanan di Bari	Samba	Samba	Jammu and Kashmir	Jammu and Kashmir	32.6440	74.9110	15453
9985574	Buna Hir	Buna Hir	Kupwara	Kupwara	Jammu and Kashmir	Jammu and Kashmir	34.5243	74.2030	6348
10677907	Bunjwah	Bunjwah	Kishtwar	Kishtwar	Jammu and Kashmir	Jammu and Kashmir	33.1458	75.9479	15899
12519444	Chadoora	Chadoora	Badgam	Badgam	Jammu and Kashmir	Jammu and Kashmir	33.9454	74.7971	6482
10434244	Darapur	Darapur	Kupwara	Kupwara	Jammu and Kashmir	Jammu and Kashmir	34.5122	74.4140	8464
13589597	Dever Inder Bug	Dever Inder Bug	Kupwara	Kupwara	Jammu and Kashmir	Jammu and Kashmir	34.4558	74.4507	10863
1272476	Doda	Doda	Doda	Doda	Jammu and Kashmir	Jammu and Kashmir	33.1492	75.5475	21605
12519446	Dooru Verinag	Dooru Verinag	Anantnag	Anantnag	Jammu and Kashmir	Jammu and Kashmir	33.5594	75.2322	22968
13353370	Drug Mulla	Drug Mulla	Kupwara	Kupwara	Jammu and Kashmir	Jammu and Kashmir	34.4853	74.2871	12930
13527012	Farward Kahuta	Farward Kahuta	Punch	Punch	Jammu and Kashmir	Jammu and Kashmir	33.8824	74.1071	5555
1271729	Ganderbal	गंदेरबल	Ganderbal	Ganderbal	Jammu and Kashmir	Jammu and Kashmir	34.2262	74.7748	28233
9985580	Gulgam	Gulgam	Kupwara	Kupwara	Jammu and Kashmir	Jammu and Kashmir	34.5500	74.2173	15587
1270529	Hajan	Hajan	Bandipore	Bandipore	Jammu and Kashmir	Jammu and Kashmir	34.2989	74.6168	13239
1270439	Handwara	Handwara	Kupwara	Kupwara	Jammu and Kashmir	Jammu and Kashmir	34.3968	74.2814	13600
1431383	Hanjishart	Hanjishart	Kupwara	Kupwara	Jammu and Kashmir	Jammu and Kashmir	34.3930	74.3402	1431383
13734198	Hanjishart	Hanjishart	Baramula	Baramula	Jammu and Kashmir	Jammu and Kashmir	34.3931	74.3403	1431395
1270056	Hiranagar	Hiranagar	Kathua	Kathua	Jammu and Kashmir	Jammu and Kashmir	32.4549	75.2719	9446
1269321	Jammu	जम्मू	Jammu	Jammu	Jammu and Kashmir	Jammu and Kashmir	32.7353	74.8617	576198
13353374	Jammu Cantonment	Jammu Cantonment	Jammu	Jammu	Jammu and Kashmir	Jammu and Kashmir	32.7044	74.8611	28396
1267486	Kathua	कठुआ	Kathua	Kathua	Jammu and Kashmir	Jammu and Kashmir	32.3694	75.5254	59866
1267448	Katra	Katra	Reasi	Reasi	Jammu and Kashmir	Jammu and Kashmir	32.9917	74.9320	9106
1266829	Khaur	Khaur	Jammu	Jammu	Jammu and Kashmir	Jammu and Kashmir	32.6027	74.8092	6690
13353361	Khore	Khore	Jammu	Jammu	Jammu and Kashmir	Jammu and Kashmir	32.8226	74.5113	6931
1266646	Khreuh	Khreuh	Pulwama	Pulwama	Jammu and Kashmir	Jammu and Kashmir	34.0189	74.9991	9851
1266475	Kishtwar	Kishtwar	Kishtwar	Kishtwar	Jammu and Kashmir	Jammu and Kashmir	33.3135	75.7673	20553
11185623	Kokernag	Kokernag	Anantnag	Anantnag	Jammu and Kashmir	Jammu and Kashmir	33.5785	75.3181	6553
10002798	Kopawor	Kopawor	Kupwara	Kupwara	Jammu and Kashmir	Jammu and Kashmir	34.5286	74.2640	21771
10606880	Kralapur	Kralapur	Badgam	Badgam	Jammu and Kashmir	Jammu and Kashmir	33.9995	74.8133	13889
1265734	Kulgam	कुलगाम	Kulgam	Kulgam	Jammu and Kashmir	Jammu and Kashmir	33.6446	75.0192	23584
6268046	Kupwara	Kupwara	Baramula	Baramula	Jammu and Kashmir	Jammu and Kashmir	34.0306	74.2642	14711
13731792	Lasjan	Lasjan	Srinagar	Srinagar	Jammu and Kashmir	Jammu and Kashmir	34.0425	74.8698	5281
1264513	Magam	Magam	Baramula	Baramula	Jammu and Kashmir	Jammu and Kashmir	34.0926	74.5902	5470
1430152	Majhiari	Majhiari	Punch	Punch	Jammu and Kashmir	Jammu and Kashmir	33.5969	74.2253	5033
13353367	Mattan	Mattan	Anantnag	Anantnag	Jammu and Kashmir	Jammu and Kashmir	33.7630	75.2090	9246
13353368	Mehmood Pora	Mehmood Pora	Kulgam	Kulgam	Jammu and Kashmir	Jammu and Kashmir	33.6874	74.9952	10910
13353363	Nagam	Nagam	Badgam	Badgam	Jammu and Kashmir	Jammu and Kashmir	33.9264	74.7919	7365
1262160	Nagrota	Nagrota	Jammu	Jammu	Jammu and Kashmir	Jammu and Kashmir	32.8011	74.9132	13836
1261675	Naushahra	Naushahra	Rajauri	Rajauri	Jammu and Kashmir	Jammu and Kashmir	33.1571	74.2401	10408
1261607	Nawanshahr	Nawanshahr	Jammu	Jammu	Jammu and Kashmir	Jammu and Kashmir	32.7651	74.5277	14884
1278373	Noria	Noria	Jammu	Jammu	Jammu and Kashmir	Jammu and Kashmir	32.5209	74.7985	9662
13353357	Nowangabra	Nowangabra	Kupwara	Kupwara	Jammu and Kashmir	Jammu and Kashmir	34.3621	73.8453	5634
1260880	Pahalgam	Pahalgam	Anantnag	Anantnag	Jammu and Kashmir	Jammu and Kashmir	34.0159	75.3190	9264
1260618	Pampur	Pampur	Pulwama	Pulwama	Jammu and Kashmir	Jammu and Kashmir	34.0151	74.9189	21680
1260275	Parol	Parol	Kathua	Kathua	Jammu and Kashmir	Jammu and Kashmir	32.3460	75.4344	7800
10657255	Patha Deosar	Patha Deosar	Kulgam	Kulgam	Jammu and Kashmir	Jammu and Kashmir	33.6340	75.0719	9765
1260050	Pattan	Pattan	Baramula	Baramula	Jammu and Kashmir	Jammu and Kashmir	34.1613	74.5563	19538
10655762	Prisal	Prisal	Kulgam	Kulgam	Jammu and Kashmir	Jammu and Kashmir	33.7558	75.0421	5132
1259251	Pulwama	Pulwama	Pulwama	Pulwama	Jammu and Kashmir	Jammu and Kashmir	33.8740	74.8996	20071
1167718	Punch	Punch	Punch	Punch	Jammu and Kashmir	Jammu and Kashmir	33.7703	74.0925	28197
1259102	Qazigund	Qazigund	Anantnag	Anantnag	Jammu and Kashmir	Jammu and Kashmir	33.6383	75.1426	9871
13353371	Quimoh	Quimoh	Kulgam	Kulgam	Jammu and Kashmir	Jammu and Kashmir	33.7215	75.0856	13138
13353372	R.S. Pora	R.S. Pora	Jammu	Jammu	Jammu and Kashmir	Jammu and Kashmir	32.6059	74.7334	15197
13353373	Raipur Domana	Raipur Domana	Jammu	Jammu	Jammu and Kashmir	Jammu and Kashmir	32.7984	74.7827	20238
1258891	Rajaori	Rajaori	Rajauri	Rajauri	Jammu and Kashmir	Jammu and Kashmir	33.3753	74.3092	29486
13353364	Rakh Gadi Garh	Rakh Gadi Garh	Jammu	Jammu	Jammu and Kashmir	Jammu and Kashmir	32.6692	74.8389	7588
1258715	Ramban	Ramban	Ramban	Ramban	Jammu and Kashmir	Jammu and Kashmir	33.2428	75.2351	7317
1258670	Ramgarh	Ramgarh	Samba	Samba	Jammu and Kashmir	Jammu and Kashmir	32.5084	74.9645	5612
1258635	Ramnagar	Ramnagar	Udhampur	Udhampur	Jammu and Kashmir	Jammu and Kashmir	32.8073	75.3112	8166
13353359	Rathian	Rathian	Udhampur	Udhampur	Jammu and Kashmir	Jammu and Kashmir	32.8953	75.1308	6365
1439870	Ratnu Chak	Ratnu Chak	Samba	Samba	Jammu and Kashmir	Jammu and Kashmir	32.6667	74.9267	5228
13353362	Rehambal	Rehambal	Udhampur	Udhampur	Jammu and Kashmir	Jammu and Kashmir	32.8976	75.0683	7351
1258167	Riasi	रियासी	Reasi	Reasi	Jammu and Kashmir	Jammu and Kashmir	33.0812	74.8324	8101
1257857	Safapur	Safapur	Ganderbal	Ganderbal	Jammu and Kashmir	Jammu and Kashmir	34.2606	74.6642	10471
1257545	Samba	Samba	Samba	Samba	Jammu and Kashmir	Jammu and Kashmir	32.5624	75.1199	26893
13353365	Seer Hamdan	Seer Hamdan	Anantnag	Anantnag	Jammu and Kashmir	Jammu and Kashmir	33.7887	75.2430	8233
12519447	Shangus	Shangus	Anantnag	Anantnag	Jammu and Kashmir	Jammu and Kashmir	33.6969	75.2837	7875
1256414	Shopian	शोपियां	Shupiyan	Shupiyan	Jammu and Kashmir	Jammu and Kashmir	33.7172	74.8341	16360
1255891	Sogam	Sogam	Kupwara	Kupwara	Jammu and Kashmir	Jammu and Kashmir	34.5014	74.3823	10166
1255714	Sopur	Sopur	Baramula	Baramula	Jammu and Kashmir	Jammu and Kashmir	34.2867	74.4723	71292
1430991	Soyibug	Soyibug	Badgam	Badgam	Jammu and Kashmir	Jammu and Kashmir	34.0768	74.7057	104000
1255634	Srinagar	श्रीनगर	Srinagar	Srinagar	Jammu and Kashmir	Jammu and Kashmir	34.0857	74.8055	1206419
1255478	Sumbal	Sumbal	Bandipore	Bandipore	Jammu and Kashmir	Jammu and Kashmir	34.2307	74.6472	15041
13353360	Sunderbani	Sunderbani	Rajauri	Rajauri	Jammu and Kashmir	Jammu and Kashmir	33.0484	74.4885	6930
10593072	Surankot	Surankot	Punch	Punch	Jammu and Kashmir	Jammu and Kashmir	33.6271	74.2747	6743
13353354	Talwara	Talwara	Reasi	Reasi	Jammu and Kashmir	Jammu and Kashmir	33.1048	74.7928	5125
1254993	Tangdhar	Tangdhar	Kupwara	Kupwara	Jammu and Kashmir	Jammu and Kashmir	34.3979	73.8598	9904
1254647	Thanna Mandi	Thanna Mandi	Rajauri	Rajauri	Jammu and Kashmir	Jammu and Kashmir	33.5420	74.3810	5490
1254198	Tral	Tral	Pulwama	Pulwama	Jammu and Kashmir	Jammu and Kashmir	33.9271	75.1158	17844
1254142	Tsrar Sharif	Tsrar Sharif	Badgam	Badgam	Jammu and Kashmir	Jammu and Kashmir	33.8632	74.7652	11533
1253956	Udhampur	उधमपुर	Udhampur	Udhampur	Jammu and Kashmir	Jammu and Kashmir	32.9243	75.1357	84015
1253694	Uri	Uri	Baramula	Baramula	Jammu and Kashmir	Jammu and Kashmir	34.0860	74.0320	9366
12519438	Vijaypur	Vijaypur	Samba	Samba	Jammu and Kashmir	Jammu and Kashmir	32.5653	75.0186	8044
13353366	Wail	Wail	Ganderbal	Ganderbal	Jammu and Kashmir	Jammu and Kashmir	34.2707	74.8036	8335
1431227	Watargam	Watargam	Baramula	Baramula	Jammu and Kashmir	Jammu and Kashmir	34.3194	74.3736	7015
10657182	Yaripur	Yaripur	Kulgam	Kulgam	Jammu and Kashmir	Jammu and Kashmir	33.7225	75.0181	12123
1252765	Yechagam	Yechagam	Badgam	Badgam	Jammu and Kashmir	Jammu and Kashmir	33.9873	74.7517	7461
11627234	Ara	Ara	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.7604	85.5415	13547
11626385	Arsande	Arsande	Ranchi	Ranchi	Jharkhand	Jharkhand	23.4296	85.3514	9582
11624853	Bachra	Bachra	Chatra	Chatra	Jharkhand	Jharkhand	23.6884	85.0855	12969
11184254	Bagbera	Bagbera	Purbi Singhbhum	Purbi Singhbhum	Jharkhand	Jharkhand	22.7595	86.1905	78356
1277863	Bagra	Bagra	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7333	86.3167	11364
12522831	Baliapur	Baliapur	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7225	86.5259	10097
13353430	Bandh Dih	Bandh Dih	Bokaro	Bokaro	Jharkhand	Jharkhand	23.6588	86.0173	13192
13353417	Bandhgora	Bandhgora	Bokaro	Bokaro	Jharkhand	Jharkhand	23.6214	86.1466	7859
11203670	Barajamda	Barajamda	Pashchim Singhbhum	Pashchim Singhbhum	Jharkhand	Jharkhand	22.1649	85.4272	8629
11626575	Bargawan	Bargawan	Ranchi	Ranchi	Jharkhand	Jharkhand	23.3194	85.3902	8615
1276961	Barharwa	Barharwa	Sahibganj	Sahibganj	Jharkhand	Jharkhand	24.8571	87.7790	12617
12523061	Barhi	Barhi	Hazaribag	Hazaribag	Jharkhand	Jharkhand	24.3037	85.4142	11867
1276927	Barka Kana	Barka Kana	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.6212	85.4675	18475
1276919	Barki Saria	Barki Saria	Giridih	Giridih	Jharkhand	Jharkhand	24.1759	85.8894	24134
1276819	Barwadih	Barwadih	Latehar	Latehar	Jharkhand	Jharkhand	23.8478	84.1105	7888
13353432	Basukinath	Basukinath	Dumka	Dumka	Jharkhand	Jharkhand	24.3945	87.0864	17123
13353423	Baua Kalan	Baua Kalan	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.8121	86.3647	9489
10885799	Bekobar	Bekobar	Kodarma	Kodarma	Jharkhand	Jharkhand	24.4192	85.5888	7184
1276441	Berhait	Berhait	Sahibganj	Sahibganj	Jharkhand	Jharkhand	24.8900	87.6073	9753
11628557	Bermo	Bermo	Bokaro	Bokaro	Jharkhand	Jharkhand	23.7878	85.9353	17401
1275984	Bhetia	Bhetia	Saraikela	Saraikela	Jharkhand	Jharkhand	22.7932	86.1410	174355
13353394	Bhim Kanari	Bhim Kanari	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7978	86.1949	5170
1275866	Bhojudih	Bhojudih	Bokaro	Bokaro	Jharkhand	Jharkhand	23.6396	86.4411	9109
1275446	Bishrampur	Bishrampur	Palamu	Palamu	Jharkhand	Jharkhand	24.2530	83.9250	42925
1275362	Bokaro	Bokaro	Bokaro	Bokaro	Jharkhand	Jharkhand	23.6693	86.1516	564319
11627336	Bongabar	Bongabar	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.7009	85.5239	5236
1275252	Borio	Borio	Sahibganj	Sahibganj	Jharkhand	Jharkhand	25.0344	87.5925	6964
1275097	Bundu	Bundu	Ranchi	Ranchi	Jharkhand	Jharkhand	23.1609	85.5901	21054
1274928	Chaibasa	Chaibasa	Pashchim Singhbhum	Pashchim Singhbhum	Jharkhand	Jharkhand	22.5504	85.8025	69565
10836001	Chainpur	Chainpur	Palamu	Palamu	Jharkhand	Jharkhand	24.0116	84.0467	8188
1274890	Chakradharpur	चक्रधरपुर	Pashchim Singhbhum	Pashchim Singhbhum	Jharkhand	Jharkhand	22.6761	85.6289	56531
1274881	Chakulia	Chakulia	Purbi Singhbhum	Purbi Singhbhum	Jharkhand	Jharkhand	22.4830	86.7179	16306
11184814	Chandrapura	Chandrapura	Bokaro	Bokaro	Jharkhand	Jharkhand	23.7488	86.1196	27425
1274672	Chandwa	Chandwa	Latehar	Latehar	Jharkhand	Jharkhand	23.6756	84.7401	12046
13353410	Charhi	Charhi	Hazaribag	Hazaribag	Jharkhand	Jharkhand	23.8538	85.4453	6842
1274553	Chas	चस	Bokaro	Bokaro	Jharkhand	Jharkhand	23.6356	86.1671	141640
1274536	Chatra	Chatra	Chatra	Chatra	Jharkhand	Jharkhand	24.2065	84.8709	49985
1274490	Chauparan	Chauparan	Hazaribag	Hazaribag	Jharkhand	Jharkhand	24.3870	85.2532	5361
13353397	Cherra	Cherra	Hazaribag	Hazaribag	Jharkhand	Jharkhand	24.0124	85.7500	5279
13353439	Chhota Gobindpur	Chhota Gobindpur	Purbi Singhbhum	Purbi Singhbhum	Jharkhand	Jharkhand	22.7459	86.2589	31843
11184827	Chirkunda	Chirkunda	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7477	86.7880	45508
1274073	Chitarpur	Chitarpur	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.5728	85.6535	22837
11624842	Churi	Churi	Ranchi	Ranchi	Jharkhand	Jharkhand	23.6549	85.0128	24876
11729577	Dandedih	Dandedih	Giridih	Giridih	Jharkhand	Jharkhand	24.1634	86.3273	7769
11625947	Dari	Dari	Hazaribag	Hazaribag	Jharkhand	Jharkhand	23.7219	85.3843	6405
1273241	Deoghar	देवघर	Deogarh	Deogarh	Jharkhand	Jharkhand	24.4898	86.6990	203123
1272979	Dhanbad	धनबाद	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7976	86.4299	1196214
1272902	Dhanwar	Dhanwar	Giridih	Giridih	Jharkhand	Jharkhand	24.4107	85.9818	8777
1272421	Domchanch	Domchanch	Kodarma	Kodarma	Jharkhand	Jharkhand	24.4748	85.6921	15809
1272277	Dugda	Dugda	Bokaro	Bokaro	Jharkhand	Jharkhand	23.7452	86.1718	22740
11185173	Dumarkunda	Dumarkunda	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7150	86.7935	11434
1272237	Dumka	डुम्का	Dumka	Dumka	Jharkhand	Jharkhand	24.2678	87.2485	47663
13353408	Dumra	Dumra	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7960	86.2136	6772
13353429	Egarkunr	Egarkunr	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7510	86.7694	11829
13353434	Gadhra	Gadhra	Purbi Singhbhum	Purbi Singhbhum	Jharkhand	Jharkhand	22.7467	86.2455	18801
1271750	Gamharia	Gamharia	Saraikela	Saraikela	Jharkhand	Jharkhand	22.8094	86.1034	7505
1271493	Garhwa	Garhwa	Garhwa	Garhwa	Jharkhand	Jharkhand	24.1600	83.8076	46059
1271400	Ghaghra	Ghaghra	Gumla	Gumla	Jharkhand	Jharkhand	23.2666	84.5530	8580
1271319	Ghatsila	Ghatsila	Purbi Singhbhum	Purbi Singhbhum	Jharkhand	Jharkhand	22.5853	86.4768	40624
13353435	Ghorabandha	Ghorabandha	Purbi Singhbhum	Purbi Singhbhum	Jharkhand	Jharkhand	22.7724	86.2711	20718
11625990	Gidi	Gidi	Hazaribag	Hazaribag	Jharkhand	Jharkhand	23.6909	85.3641	13356
1271175	Giridih	गिरीडीह	Giridih	Giridih	Jharkhand	Jharkhand	24.1862	86.3088	114533
1271130	Gobindpur	Gobindpur	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.8356	86.5185	11318
1271131	Gobindpur	Gobindpur	Saraikela	Saraikela	Jharkhand	Jharkhand	22.6339	86.0716	27066""",
        """1271113	Godda	गोड्डा	Godda	Godda	Jharkhand	Jharkhand	24.8270	87.2125	48480
1271005	Gomoh	Gomoh	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.8736	86.1516	31495
1270944	Gopinathpur	Gopinathpur	Saraikela	Saraikela	Jharkhand	Jharkhand	22.6630	86.0750	5255
1270827	Gua	Gua	Pashchim Singhbhum	Pashchim Singhbhum	Jharkhand	Jharkhand	22.2136	85.3877	12554
1270723	Gumia	Gumia	Bokaro	Bokaro	Jharkhand	Jharkhand	23.7975	85.8252	48141
1270722	Gumla	Gumla	Gumla	Gumla	Jharkhand	Jharkhand	23.0427	84.5443	51264
13353411	Gunghasa	Gunghasa	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.8618	86.1777	6845
13353438	Haludbani	Haludbani	Purbi Singhbhum	Purbi Singhbhum	Jharkhand	Jharkhand	22.7512	86.2099	25360
1270467	Haludpukhur	Haludpukhur	Purbi Singhbhum	Purbi Singhbhum	Jharkhand	Jharkhand	22.6011	86.1384	10485
13353412	Hariharpur	Hariharpur	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.8888	86.1307	6938
13353427	Hasir	Hasir	Bokaro	Bokaro	Jharkhand	Jharkhand	23.7735	85.8140	11195
1270164	Hazaribagh	हजारीबाग	Hazaribag	Hazaribag	Jharkhand	Jharkhand	23.9924	85.3616	153595
1270118	Hesla	हेसला	Giridih	Giridih	Jharkhand	Jharkhand	24.0631	85.8791	6286
1269862	Husainabad	Husainabad	Palamu	Palamu	Jharkhand	Jharkhand	24.5285	84.0000	29241
11626327	Irba	Irba	Ranchi	Ranchi	Jharkhand	Jharkhand	23.4553	85.4404	5210
13353426	Isri	Isri	Giridih	Giridih	Jharkhand	Jharkhand	23.9873	86.0293	9749
13353433	Jadugora	Jadugora	Purbi Singhbhum	Purbi Singhbhum	Jharkhand	Jharkhand	22.6536	86.3560	18563
1269592	Jagannathpur	Jagannathpur	Pashchim Singhbhum	Pashchim Singhbhum	Jharkhand	Jharkhand	22.2212	85.6392	7310
11626022	Jainagar	Jainagar	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.6569	85.3199	5347
1269379	Jamadoba	Jamadoba	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7167	86.4000	34774
1269300	Jamshedpur	जमशेदपुर	Purbi Singhbhum	Purbi Singhbhum	Jharkhand	Jharkhand	22.8028	86.1855	1339438
1269298	Jamtara	Jamtara	Jamtara	Jamtara	Jharkhand	Jharkhand	23.9630	86.8029	29415
13353415	Jangalpur	Jangalpur	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.8274	86.5793	7603
11628615	Jaridih	Jaridih	Bokaro	Bokaro	Jharkhand	Jharkhand	23.7657	85.9386	31882
1269175	Jasidih	जसिदिह	Deogarh	Deogarh	Jharkhand	Jharkhand	24.5138	86.6458	16338
13353420	Jena	Jena	Bokaro	Bokaro	Jharkhand	Jharkhand	23.6762	86.0181	8143
1268988	Jharia	झरिया	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7408	86.4146	86938
1268775	Jhumri Telaiya	Jhumri Telaiya	Kodarma	Kodarma	Jharkhand	Jharkhand	24.4349	85.5295	87867
1268116	Kandra	Kandra	Saraikela	Saraikela	Jharkhand	Jharkhand	22.8517	86.0519	8157
1268032	Kanke	Kanke	Ranchi	Ranchi	Jharkhand	Jharkhand	23.4348	85.3206	17560
10885747	Karma	Karma	Kodarma	Kodarma	Jharkhand	Jharkhand	24.4536	85.5508	5753
13353402	Karma Tanr	Karma Tanr	Jamtara	Jamtara	Jharkhand	Jharkhand	23.9186	86.7183	5868
13353406	Karmatanr	Karmatanr	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.8226	86.5241	6392
11628556	Karo	Karo	Bokaro	Bokaro	Jharkhand	Jharkhand	23.7852	85.9783	39305
11628608	Kathhara	Kathhara	Bokaro	Bokaro	Jharkhand	Jharkhand	23.7638	85.8847	22080
1267439	Katras	Katras	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7975	86.2983	57349
11627210	Kedia	Kedia	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.7945	85.5872	16054
1267280	Kenduadih	Kenduadih	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7360	86.3740	9032
1267121	Khalari	Khalari	Ranchi	Ranchi	Jharkhand	Jharkhand	23.6506	85.0074	20010
13353400	Kharkhari	Kharkhari	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7776	86.2392	5656
1266873	Kharsawan	Kharsawan	Saraikela	Saraikela	Jharkhand	Jharkhand	22.7909	85.8310	7216
1266622	Khunti	Khunti	Khunti	Khunti	Jharkhand	Jharkhand	23.0760	85.2782	36390
1266414	Kodarma	कोडरमा	Kodarma	Kodarma	Jharkhand	Jharkhand	24.4675	85.5940	24633
10883317	Konra	Konra	Hazaribag	Hazaribag	Jharkhand	Jharkhand	24.3103	85.4221	8258
13353440	Kopali	Kopali	Saraikela	Saraikela	Jharkhand	Jharkhand	22.8372	86.1916	43256
1265773	Kuju	Kuju	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.7254	85.5102	21356
11018526	Kumarpur	Kumarpur	Pakur	Pakur	Jharkhand	Jharkhand	24.6813	87.8411	7153
13353416	Kurpania	Kurpania	Bokaro	Bokaro	Jharkhand	Jharkhand	23.7917	85.9323	7789
11626060	Lapanga	Lapanga	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.6333	85.3770	8017
1265025	Latehar	Latehar	Latehar	Latehar	Jharkhand	Jharkhand	23.7442	84.4998	26981
1264839	Lohardaga	Lohardaga	Lohardaga	Lohardaga	Jharkhand	Jharkhand	23.4331	84.6799	57411
1264551	Madhupur	Madhupur	Deogarh	Deogarh	Jharkhand	Jharkhand	24.2742	86.6393	55238
1264473	Mahagama	Mahagama	Godda	Godda	Jharkhand	Jharkhand	25.0343	87.3187	10969
11729562	Maheshlundi	Maheshlundi	Giridih	Giridih	Jharkhand	Jharkhand	24.1760	86.2662	7389
13353405	Mahlidih	Mahlidih	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.8081	86.3542	6381
13353395	Mahuda	Mahuda	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7253	86.2769	5196
9161141	Maithon	Maithon	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7800	86.8100	18830
1264248	Majhiaon Kalan	Majhiaon Kalan	Garhwa	Garhwa	Jharkhand	Jharkhand	24.3243	83.8161	18349
1264070	Malkera	Malkera	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7821	86.2877	12591
1263832	Mandu	Mandu	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.7946	85.4687	10223
13353441	Mango	Mango	Purbi Singhbhum	Purbi Singhbhum	Jharkhand	Jharkhand	22.8275	86.2164	223805
1263651	Manoharpur	Manoharpur	Pashchim Singhbhum	Pashchim Singhbhum	Jharkhand	Jharkhand	22.3746	85.1923	13189
10883452	Marai Kalan	Marai Kalan	Hazaribag	Hazaribag	Jharkhand	Jharkhand	24.0211	85.3506	10447
11627340	Marar	Marar	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.6712	85.5084	5298
11686579	Masratu	Masratu	Hazaribag	Hazaribag	Jharkhand	Jharkhand	23.9825	85.3238	5996
13353401	Matigara	Matigara	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7811	86.1776	5685
1273626	Medininagar	डाल्टनगंज	Palamu	Palamu	Jharkhand	Jharkhand	24.0397	84.0658	78396
11185839	Meghahatuburu	Meghahatuburu	Pashchim Singhbhum	Pashchim Singhbhum	Jharkhand	Jharkhand	22.0724	85.2692	5992
13353413	Mera	Mera	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7556	86.7944	7051
10883531	Meru	Meru	Hazaribag	Hazaribag	Jharkhand	Jharkhand	24.0097	85.4673	7780
13353404	Muraidih	Muraidih	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.8098	86.2387	6360
1262382	Mushabani	Mushabani	Purbi Singhbhum	Purbi Singhbhum	Jharkhand	Jharkhand	22.5114	86.4571	32761
13353422	Nagri Kalan	Nagri Kalan	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.8164	86.3437	9410
13353398	Narra	Narra	Bokaro	Bokaro	Jharkhand	Jharkhand	23.7817	86.1007	5390
1261283	Nirsa	Nirsa	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7844	86.7069	14794
1261242	Noamundi	Noamundi	Pashchim Singhbhum	Pashchim Singhbhum	Jharkhand	Jharkhand	22.1609	85.5042	17954
11625972	Orla	Orla	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.7226	85.4886	5809
1260824	Pakur	Pakur	Pakur	Pakur	Jharkhand	Jharkhand	24.6393	87.8424	45840
13353414	Panchet	Panchet	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.6881	86.7574	7296
13353425	Panrra	Panrra	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.8002	86.7228	9563
11729555	Paratdiha	Paratdiha	Giridih	Giridih	Jharkhand	Jharkhand	24.1638	86.3070	8854
1260134	Pathardih	Pathardih	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.6658	86.4317	45276
13353424	Patra	Patra	Sahibganj	Sahibganj	Jharkhand	Jharkhand	24.9696	87.8423	9536
1260063	Patratu	Patratu	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.6651	85.3035	32899
11729544	Patrodih	Patrodih	Giridih	Giridih	Jharkhand	Jharkhand	24.1584	86.3171	5293
10883450	Pelawal	Pelawal	Hazaribag	Hazaribag	Jharkhand	Jharkhand	24.0158	85.3379	14848
13353403	Phulwartanr	Phulwartanr	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7730	86.2321	5884
11127930	Phusro	Phusro	Bokaro	Bokaro	Jharkhand	Jharkhand	23.7564	86.0051	185555
13353407	Pondarkanali	Pondarkanali	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7702	86.3516	6611
13353418	Purihasa	Purihasa	Purbi Singhbhum	Purbi Singhbhum	Jharkhand	Jharkhand	22.7445	86.1930	7897
1258937	Rajabhita	Rajabhita	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.8667	86.3333	8820
1258843	Rajmahal	Rajmahal	Sahibganj	Sahibganj	Jharkhand	Jharkhand	25.0530	87.8305	22514
1258686	Ramgarh	Ramgarh	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.6303	85.5216	88781
1258526	Ranchi	राँची	Ranchi	Ranchi	Jharkhand	Jharkhand	23.3432	85.3094	1120374
13353421	Rasikpur	Rasikpur	Dumka	Dumka	Jharkhand	Jharkhand	24.2855	87.2538	8320
1258323	Ratu	Ratu	Ranchi	Ranchi	Jharkhand	Jharkhand	23.4204	85.2146	22379
1258293	Ray	Ray	Ranchi	Ranchi	Jharkhand	Jharkhand	23.6843	85.0546	6977
11625994	Religara	Religara	Hazaribag	Hazaribag	Jharkhand	Jharkhand	23.7128	85.3610	8239
1257794	Sahibganj	Sahibganj	Sahibganj	Sahibganj	Jharkhand	Jharkhand	25.2443	87.6348	95890
13353409	Sahnidih	Sahnidih	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7819	86.2506	6777
11018519	Sangrampur	Sangrampur	Pakur	Pakur	Jharkhand	Jharkhand	24.6739	87.8468	6184
11627339	Sanri	Sanri	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.6829	85.5058	6186
1257263	Saraikela	Saraikela	Saraikela	Saraikela	Jharkhand	Jharkhand	22.6996	85.9313	14252
11628594	Saram	Saram	Bokaro	Bokaro	Jharkhand	Jharkhand	23.7625	85.8300	15212
13353436	Sarjamda	Sarjamda	Purbi Singhbhum	Purbi Singhbhum	Jharkhand	Jharkhand	22.7476	86.2257	23788
13353428	Satgawan	Satgawan	Palamu	Palamu	Jharkhand	Jharkhand	24.5480	84.2820	11811
11626023	Saunda	Saunda	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.6645	85.3269	81915
11627342	Seota	Seota	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.6680	85.5205	6554
11627388	Sewai	Sewai	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.6175	85.6783	7874
10835985	Shahpur	Shahpur	Palamu	Palamu	Jharkhand	Jharkhand	24.0312	84.0543	13513
13353399	Sialgudri	Sialgudri	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7605	86.3516	5450
1256335	Sijua	Sijua	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7762	86.3303	31537
1256246	Simdega	सिमडेगा	Simdega	Simdega	Jharkhand	Jharkhand	22.6152	84.5021	42944
13353396	Sinduria	Sinduria	Garhwa	Garhwa	Jharkhand	Jharkhand	24.3900	83.6037	5262
1256122	Sini	Sini	Saraikela	Saraikela	Jharkhand	Jharkhand	22.7933	85.9454	6382
11626032	Sirka	Sirka	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.6456	85.4333	19871
11729058	Sirsia	Sirsia	Giridih	Giridih	Jharkhand	Jharkhand	24.2120	86.3131	7181
13353437	Siuliban	Siuliban	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.7486	86.7848	24202
13353419	Tanr Balidih	Tanr Balidih	Bokaro	Bokaro	Jharkhand	Jharkhand	23.6685	86.0504	7982
11686719	Taping	Taping	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.8368	85.4945	5080
11626434	Tati	Tati	Ranchi	Ranchi	Jharkhand	Jharkhand	23.3772	85.4379	12878
13353431	Telo	Telo	Bokaro	Bokaro	Jharkhand	Jharkhand	23.8179	86.1209	14274
13353393	Termi	Termi	Bokaro	Bokaro	Jharkhand	Jharkhand	23.7700	86.0623	5111
11727011	Tilodih	Tilodih	Giridih	Giridih	Jharkhand	Jharkhand	24.2118	86.2474	6970
1254435	Tinpahar	Tinpahar	Sahibganj	Sahibganj	Jharkhand	Jharkhand	24.9833	87.7333	5336
11625967	Topa	Topa	Ramgarh	Ramgarh	Jharkhand	Jharkhand	23.7362	85.4729	5028
1254231	Topchanchi	Topchanchi	Dhanbad	Dhanbad	Jharkhand	Jharkhand	23.9038	86.1979	6082
1254216	Torpa	Torpa	Khunti	Khunti	Jharkhand	Jharkhand	22.9361	85.0889	8592
1254209	Toto	Toto	Gumla	Gumla	Jharkhand	Jharkhand	23.1334	84.5280	5237
11625366	Tundhul	Tundhul	Ranchi	Ranchi	Jharkhand	Jharkhand	23.3247	85.2447	11190
1276955	patamda	patamda	Hazaribag	Hazaribag	Jharkhand	Jharkhand	24.3000	85.4167	10655
10846455	Adduru	Adduru	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.9205	74.9566	5426
1279306	Afzalpur	Afzalpur	Gulbarga	Gulbarga	Karnataka	Karnataka	17.1999	76.3602	27088
1279161	Ajjampur	Ajjampur	Chikmagalur	Chikmagalur	Karnataka	Karnataka	13.7279	76.0068	10795
1279068	Aland	आलंद	Gulbarga	Gulbarga	Karnataka	Karnataka	17.5643	76.5685	42371
13353457	Allipura	Allipura	Chikkaballapur	Chikkaballapur	Karnataka	Karnataka	13.4885	77.4586	9930
1278973	Alnavar	Alnavar	Dharwad	Dharwad	Karnataka	Karnataka	15.4273	74.7411	17228
1278953	Alur	Alur	Hassan	Hassan	Karnataka	Karnataka	12.9780	75.9909	6604
1278785	Amingarh	Amingarh	Bagalkot	Bagalkot	Karnataka	Karnataka	16.0566	75.9477	15073
1278609	Anekal	आनॆकल	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	12.7111	77.6956	44260
1278551	Ankola	अंकोल	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	14.6605	74.3047	22249
1278540	Annigeri	Annigeri	Dharwad	Dharwad	Karnataka	Karnataka	15.4251	75.4335	28267
1278393	Arkalgud	Arkalgud	Hassan	Hassan	Karnataka	Karnataka	12.7617	76.0603	16810
10853355	Arshakunti	Arshakunti	Bangalore Rural	Bangalore Rural	Karnataka	Karnataka	13.0785	77.4225	10567
1278354	Arsikere	अरसीकेरे	Hassan	Hassan	Karnataka	Karnataka	13.3145	76.2570	53216
1278208	Athani	अथणी	Belgaum	Belgaum	Karnataka	Karnataka	16.7261	75.0642	47842
1278181	Attibele	अतिबेले	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	12.7781	77.7726	20532
1278156	Aurad	Aurad	Bidar	Bidar	Karnataka	Karnataka	18.2540	77.4176	19849
10846439	Badagal Ulipadi	Badagal Ulipadi	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.9521	74.9582	7062
10845400	Badagrama	Badagrama	Udupi	Udupi	Karnataka	Karnataka	13.1911	74.7472	8117""",
        """1278017	Badami	Badami	Bagalkot	Bagalkot	Karnataka	Karnataka	15.9149	75.6768	30943
1277936	Bagalkot	बागलकोट	Bagalkot	Bagalkot	Karnataka	Karnataka	16.1867	75.6961	111933
1277909	Bagepalli	Bagepalli	Chikkaballapur	Chikkaballapur	Karnataka	Karnataka	13.7834	77.7967	27011
1277765	Bail-Hongal	Bail-Hongal	Belgaum	Belgaum	Karnataka	Karnataka	15.8137	74.8589	49182
10846419	Bajpe	Bajpe	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.9803	74.8832	9701
1276509	Ballari	बळ्ळारी	Ballari	Ballari	Karnataka	Karnataka	15.1420	76.9240	410445
1277408	Banavar	Banavar	Hassan	Hassan	Karnataka	Karnataka	13.4103	76.1631	7827
1277320	Bangarapet	Bangarapet	Kolar	Kolar	Karnataka	Karnataka	12.9912	78.1780	44849
1277283	Bankapur	Bankapur	Haveri	Haveri	Karnataka	Karnataka	14.9230	75.2622	22529
1277255	Bannur	Bannur	Mysore	Mysore	Karnataka	Karnataka	12.3330	76.8620	25455
1277201	Bantval	Bantval	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.8905	75.0349	40155
1276783	Basavakalyan	बसभकल्याण	Bidar	Bidar	Karnataka	Karnataka	17.8744	76.9497	69717
1276782	Basavana Bagevadi	Basavana Bagevadi	Bijapur	Bijapur	Karnataka	Karnataka	16.5728	75.9725	33198
10854217	Bashettihalli	Bashettihalli	Bangalore Rural	Bangalore Rural	Karnataka	Karnataka	13.2616	77.5538	7943
1276533	Belagavi	बेलगाँव	Belgaum	Belgaum	Karnataka	Karnataka	15.8521	74.5045	490045
1276506	Belluru	Belluru	Mandya	Mandya	Karnataka	Karnataka	12.9814	76.7331	7626
1276491	Beltangadi	Beltangadi	Shimoga	Shimoga	Karnataka	Karnataka	13.9833	75.3000	7676
12720101	Belthangady	Belthangady	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.9880	75.2824	7635
1276486	Belur	Belur	Hassan	Hassan	Karnataka	Karnataka	13.1656	75.8652	22484
13353455	Belvata	Belvata	Mysore	Mysore	Karnataka	Karnataka	12.3554	76.6496	8605
1277333	Bengaluru	बंगलौर	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	12.9719	77.5937	8495492
10941117	Benkanhalli	Benkanhalli	Belgaum	Belgaum	Karnataka	Karnataka	15.8641	74.4570	10999
1276399	Bethamangala	बेतमंगला	Kolar	Kolar	Karnataka	Karnataka	13.0085	78.3282	10413
1276321	Bhadravati	Bhadravati	Shimoga	Shimoga	Karnataka	Karnataka	13.8485	75.7050	163903
10899484	Bhairapura	Bhairapura	Mysore	Mysore	Karnataka	Karnataka	12.2200	76.8987	14276
1276219	Bhalki	Bhalki	Bidar	Bidar	Karnataka	Karnataka	18.0435	77.2060	40333
1276067	Bhatkal	Bhatkal	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	13.9853	74.5553	32000
13353453	Bhimarayanagudi	Bhimarayanagudi	Yadgir	Yadgir	Karnataka	Karnataka	16.7263	76.7978	8029
1275740	Bidadi	Bidadi	Ramanagara	Ramanagara	Karnataka	Karnataka	12.7993	77.3865	9917
1275738	Bidar	बीदर	Bidar	Bidar	Karnataka	Karnataka	17.9080	77.5152	216020
1275619	Bilgi	Bilgi	Bagalkot	Bagalkot	Karnataka	Karnataka	16.3471	75.6180	17792
1275488	Birur	Birur	Chikmagalur	Chikmagalur	Karnataka	Karnataka	13.5972	75.9717	23493
13353444	Bobruwada	Bobruwada	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	14.6530	74.2936	5409
10896979	Bogadi	Bogadi	Mysore	Mysore	Karnataka	Karnataka	12.3030	76.5982	9041
6695468	Bommasandra Industrial Area	Bommasandra Industrial Area	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	12.8177	77.6842	15254
1275016	Byadgi	Byadgi	Haveri	Haveri	Karnataka	Karnataka	14.6732	75.4868	30014
1277759	Byndoor	Byndoor	Udupi	Udupi	Karnataka	Karnataka	13.8667	74.6333	20323
1274862	Challakere	चल्लकेरे	Chitradurga	Chitradurga	Karnataka	Karnataka	14.3180	76.6517	55194
1274821	Chamrajnagar	Chamrajnagar	Chamrajnagar	Chamrajnagar	Karnataka	Karnataka	11.9231	76.9395	69875
1274642	Channagiri	चन्नगिरि	Davanagere	Davanagere	Karnataka	Karnataka	14.0240	75.9258	21313
1274641	Channapatna	चन्नपटण	Ramanagara	Ramanagara	Karnataka	Karnataka	12.6514	77.2067	71942
1274640	Channarayapatna	Channarayapatna	Hassan	Hassan	Karnataka	Karnataka	12.9064	76.3877	40417
1274445	Chelur	Chelur	Chikkaballapur	Chikkaballapur	Karnataka	Karnataka	13.7076	78.0992	5911
1274243	Chik Ballapur	Chik Ballapur	Chikkaballapur	Chikkaballapur	Karnataka	Karnataka	13.4351	77.7279	63652
1274242	Chik Banavar	Chik Banavar	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	13.0822	77.5019	14409
1274228	Chikjajur	Chikjajur	Chitradurga	Chitradurga	Karnataka	Karnataka	14.1267	76.1408	6236
6692844	Chikkabidarakallu	Chikkabidarakallu	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	13.0516	77.4884	11554
1274220	Chikmagalur	Chikmagalur	Chikmagalur	Chikmagalur	Karnataka	Karnataka	13.3223	75.7740	121484
1274219	Chiknayakanhalli	Chiknayakanhalli	Tumkur	Tumkur	Karnataka	Karnataka	13.4161	76.6206	24292
1274218	Chikodi	चिकोडी	Belgaum	Belgaum	Karnataka	Karnataka	16.4290	74.5859	38307
1274169	Chincholi	Chincholi	Gulbarga	Gulbarga	Karnataka	Karnataka	17.4651	77.4187	20897
1274129	Chintamani	Chintamani	Chikkaballapur	Chikkaballapur	Karnataka	Karnataka	13.4005	78.0517	76068
12719978	Chitaguppa	Chitaguppa	Bidar	Bidar	Karnataka	Karnataka	17.6974	77.2152	25298
1274077	Chitapur	Chitapur	Gulbarga	Gulbarga	Karnataka	Karnataka	17.1236	77.0824	31299
1274056	Chitradurga	चित्रदुर्ग	Chitradurga	Chitradurga	Karnataka	Karnataka	14.2226	76.4004	145853
1258744	Closepet	Closepet	Ramanagara	Ramanagara	Karnataka	Karnataka	12.7218	77.2815	95167
1273574	Dandeli	डन्डेलि	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	15.2667	74.6167	52295
1273368	Davangere	Davangere	Davanagere	Davanagere	Karnataka	Karnataka	14.4669	75.9269	435128
7909857	Devadurga	देवादुर्गा	Raichur	Raichur	Karnataka	Karnataka	16.4231	76.9358	28929
1273123	Devanahalli	देवनहल्ली	Bangalore Rural	Bangalore Rural	Karnataka	Karnataka	13.2465	77.7118	28051
1272473	Doddaballapura	Doddaballapura	Bangalore Rural	Bangalore Rural	Karnataka	Karnataka	13.2945	77.5378	93105
11333576	Dommasandra	Dommasandra	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	12.8779	77.7535	12610
13353449	Donimalai Township	Donimalai Township	Ballari	Ballari	Karnataka	Karnataka	15.0604	76.5922	6672
8335333	Electronic City Phase I	Electronic City Phase I	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	12.8549	77.6633	76348
1272066	Elivala	Elivala	Mysore	Mysore	Karnataka	Karnataka	12.3578	76.5407	9826
1260553	French Rocks	French Rocks	Mandya	Mandya	Karnataka	Karnataka	12.5009	76.6742	20399
1271850	Gadag	Gadag	Gadag	Gadag	Karnataka	Karnataka	15.4298	75.6297	172612
8740017	Gadag-Betageri	Gadag-Betageri	Gadag	Gadag	Karnataka	Karnataka	15.4167	75.6167	172813
1271789	Gajendragarh	Gajendragarh	Gadag	Gadag	Karnataka	Karnataka	15.7363	75.9698	32359
1271662	Gangavati	Gangavati	Koppal	Koppal	Karnataka	Karnataka	15.4313	76.5293	114642
1271642	Gangolli	Gangolli	Udupi	Udupi	Karnataka	Karnataka	13.6502	74.6707	15200
10899481	Gargeswari	Gargeswari	Mysore	Mysore	Karnataka	Karnataka	12.2392	76.8945	5343
1271459	Gauribidanur	Gauribidanur	Chikkaballapur	Chikkaballapur	Karnataka	Karnataka	13.6107	77.5174	37947
13353452	Gogipeth	Gogipeth	Yadgir	Yadgir	Karnataka	Karnataka	16.7352	76.7443	7544
1271067	Gokak	Gokak	Belgaum	Belgaum	Karnataka	Karnataka	16.1690	74.8239	79121
13353454	Gokak Falls	Gokak Falls	Belgaum	Belgaum	Karnataka	Karnataka	16.1879	74.7776	8080
1271064	Gokarna	गोकर्ण	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	14.5500	74.3167	25851
10974014	Gonikoppal	Gonikoppal	Kodagu	Kodagu	Karnataka	Karnataka	12.1830	75.9294	8306
1270898	Gorur	Gorur	Hassan	Hassan	Karnataka	Karnataka	12.8230	76.0646	6192
1270824	Gubbi	गुबबि	Tumkur	Tumkur	Karnataka	Karnataka	13.3122	76.9410	18446
1270806	Gudibanda	Gudibanda	Chikkaballapur	Chikkaballapur	Karnataka	Karnataka	13.6710	77.7041	9441
1270790	Gudur	Gudur	Bagalkot	Bagalkot	Karnataka	Karnataka	15.9391	75.9141	11969
1270750	Guledagudda	Guledagudda	Bagalkot	Bagalkot	Karnataka	Karnataka	16.0502	75.7900	33851
1270686	Gundlupet	Gundlupet	Chamrajnagar	Chamrajnagar	Karnataka	Karnataka	11.8100	76.6903	28105
1270627	Gurmatkal	Gurmatkal	Yadgir	Yadgir	Karnataka	Karnataka	16.8677	77.3909	20614
1269849	Hadagalli	Hadagalli	Vijayanagar	Vijayanagar	Karnataka	Karnataka	15.0205	75.9318	27967
1270482	Haliyal	हलियाल	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	15.3286	74.7564	24238
1270448	Hampi	हंपी	Vijayanagar	Vijayanagar	Karnataka	Karnataka	15.3352	76.4603	10000
1270435	Hangal	Hangal	Haveri	Haveri	Karnataka	Karnataka	14.7646	75.1246	28159
1270402	Hanur	Hanur	Chamrajnagar	Chamrajnagar	Karnataka	Karnataka	12.0874	77.3021	11066
1270349	Harihar	हरिहर	Davanagere	Davanagere	Karnataka	Karnataka	14.5129	75.8072	83219
1270287	Harpanahalli	Harpanahalli	Vijayanagar	Vijayanagar	Karnataka	Karnataka	14.7877	75.9886	47039
1270239	Hassan	हसन	Hassan	Hassan	Karnataka	Karnataka	13.0071	76.0962	155006
1269850	Hatti	Hatti	Raichur	Raichur	Karnataka	Karnataka	16.1984	76.6604	16278
1270171	Haveri	Haveri	Haveri	Haveri	Karnataka	Karnataka	14.7935	75.4045	67102
6695467	Hebbagodi	हेब्बगोडी	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	12.8263	77.6809	34827
1270151	Heggadadevankote	Heggadadevankote	Mysore	Mysore	Karnataka	Karnataka	12.0881	76.3296	14313
10896954	Hinakallu	Hinakallu	Mysore	Mysore	Karnataka	Karnataka	12.3304	76.6021	23162
10941137	Hindalgi	Hindalgi	Belgaum	Belgaum	Karnataka	Karnataka	15.8750	74.4720	13741
1270036	Hirekerur	Hirekerur	Haveri	Haveri	Karnataka	Karnataka	14.4551	75.3952	19191
1270032	Hiriyur	Hiriyur	Chitradurga	Chitradurga	Karnataka	Karnataka	13.9445	76.6172	56416
1269990	Holalkere	होललकेरे	Chitradurga	Chitradurga	Karnataka	Karnataka	14.0429	76.1850	15783
1269985	Holenarasipura	Holenarasipura	Hassan	Hassan	Karnataka	Karnataka	12.7864	76.2433	29974
1269979	Homnabad	Homnabad	Bidar	Bidar	Karnataka	Karnataka	17.7707	77.1252	44483
1269970	Honnali	Honnali	Davanagere	Davanagere	Karnataka	Karnataka	14.2398	75.6451	17928
1269976	Honnavar	Honnavar	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	14.2809	74.4450	19109
1269943	Hosadurga	होसदुर्ग	Chitradurga	Chitradurga	Karnataka	Karnataka	13.7963	76.2841	28370
1269947	Hosakote	Hosakote	Tumkur	Tumkur	Karnataka	Karnataka	14.2760	77.1683	11692
1269946	Hosanagara	होसनगर	Shimoga	Shimoga	Karnataka	Karnataka	13.9139	75.0650	5839
1269935	Hosapete	होसपेटे	Vijayanagar	Vijayanagar	Karnataka	Karnataka	15.2695	76.3871	206167
1269936	Hoskote	होसकोटे	Bangalore Rural	Bangalore Rural	Karnataka	Karnataka	13.0707	77.7981	56980
1269920	Hubballi	Hubballi	Dharwad	Dharwad	Karnataka	Karnataka	15.3478	75.1338	943788
1269908	Hukeri	हुकेरी	Belgaum	Belgaum	Karnataka	Karnataka	16.2308	74.6024	22988
1269897	Huliyar	Huliyar	Tumkur	Tumkur	Karnataka	Karnataka	13.5836	76.5423	14304
6695224	Hunasamaranahalli	हुणसमारनहल्ली	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	13.1438	77.6170	13389
1269876	Hungund	Hungund	Bagalkot	Bagalkot	Karnataka	Karnataka	16.0621	76.0586	20877
1269873	Hunsur	Hunsur	Mysore	Mysore	Karnataka	Karnataka	12.3036	76.2927	50865
10896944	Hutagalli	Hutagalli	Mysore	Mysore	Karnataka	Karnataka	12.3417	76.5863	18308
1269784	Ilkal	Ilkal	Bagalkot	Bagalkot	Karnataka	Karnataka	15.9592	76.1135	60242
1269751	Indi	Indi	Bijapur	Bijapur	Karnataka	Karnataka	17.1774	75.9526	38217
1269602	Jagalur	Jagalur	Davanagere	Davanagere	Karnataka	Karnataka	14.5196	76.3392	17257
10979212	Jali	Jali	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	13.9901	74.5307	10802
1269328	Jamkhandi	Jamkhandi	Bagalkot	Bagalkot	Karnataka	Karnataka	16.5046	75.2915	68938
1269057	Jevargi	जेवर्गी	Gulbarga	Gulbarga	Karnataka	Karnataka	17.0139	76.7732	25686
1268920	Jigani	Jigani	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	12.7861	77.6385	17036
1268705	Kadakola	Kadakola	Mysore	Mysore	Karnataka	Karnataka	12.1918	76.6657	6436
10854447	Kadiganahalli	Kadiganahalli	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	13.1687	77.6282	6587
1268662	Kadur	Kadur	Chikmagalur	Chikmagalur	Karnataka	Karnataka	13.5528	76.0116	34151
10975820	Kakti	Kakti	Belgaum	Belgaum	Karnataka	Karnataka	15.9316	74.5260	13946
1270752	Kalaburagi	गुलबर्ग	Gulbarga	Gulbarga	Karnataka	Karnataka	17.3358	76.8376	543147
1268434	Kalghatgi	Kalghatgi	Dharwad	Dharwad	Karnataka	Karnataka	15.1831	74.9710	16917
8441674	Kamalapuram	Kamalapuram	Vijayanagar	Vijayanagar	Karnataka	Karnataka	15.3044	76.4765	25552
1268273	Kamalnagar	Kamalnagar	Bidar	Bidar	Karnataka	Karnataka	18.2310	77.1791	10252
1268214	Kampli	Kampli	Vijayanagar	Vijayanagar	Karnataka	Karnataka	15.4063	76.6001	39307
1268189	Kanakapura	कनकपुरा	Ramanagara	Ramanagara	Karnataka	Karnataka	12.5465	77.4201	54014
10975825	Kangarali-budrukh	Kangarali-budrukh	Belgaum	Belgaum	Karnataka	Karnataka	15.9052	74.5113	10496
10941138	Kangarali-khurd	Kangarali-khurd	Belgaum	Belgaum	Karnataka	Karnataka	15.8954	74.4990	8204
8224280	Kargal	Kargal	Shimoga	Shimoga	Karnataka	Karnataka	14.1883	74.8127	10847
1267739	Karkala	Karkala	Udupi	Udupi	Karnataka	Karnataka	13.2143	74.9923	25800
1267635	Karwar	करवर	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	14.8136	74.1297	77139
10855447	Kawlet	Kawlet	Haveri	Haveri	Karnataka	Karnataka	14.5223	75.7746	6265
1267239	Kerur	Kerur	Bagalkot	Bagalkot	Karnataka	Karnataka	16.0138	75.5463	19731
1267065	Khanapur	Khanapur	Belgaum	Belgaum	Karnataka	Karnataka	15.6397	74.5085	19309
1266402	Kodigenahalli	कोडिगेनहल्ली	Tumkur	Tumkur	Karnataka	Karnataka	13.7214	77.3863	5727
13353451	Kodiyal	Kodiyal	Haveri	Haveri	Karnataka	Karnataka	14.5167	75.7896	7061
10846421	Kolambe	Kolambe	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.9647	74.9086	5592
1266305	Kolar	Kolar	Kolar	Kolar	Karnataka	Karnataka	13.1377	78.1300	138462
1266267	Kollegal	Kollegal	Chamrajnagar	Chamrajnagar	Karnataka	Karnataka	12.1545	77.1105	57149
13353459	Konaje	Konaje	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.7970	75.5102	11368
1266222	Konanur	Konanur	Hassan	Hassan	Karnataka	Karnataka	12.6302	76.0504	9555""",
        """1266178	Konnur	Konnur	Belgaum	Belgaum	Karnataka	Karnataka	16.2014	74.7489	19386
1266155	Koppa	Koppa	Chikmagalur	Chikmagalur	Karnataka	Karnataka	13.5304	75.3633	5124
1266154	Koppal	कोप्पल	Koppal	Koppal	Karnataka	Karnataka	15.3452	76.1548	70698
1266126	Koratagere	कोरटगेरे	Tumkur	Tumkur	Karnataka	Karnataka	13.5220	77.2373	15265
10759174	Koteshwar	Koteshwar	Udupi	Udupi	Karnataka	Karnataka	13.5894	74.6962	10229
1265905	Kotturu	Kotturu	Vijayanagar	Vijayanagar	Karnataka	Karnataka	14.8244	76.2201	26289
1265854	Krishnarajasagara	Krishnarajasagara	Mysore	Mysore	Karnataka	Karnataka	12.4398	76.3828	35805
1265852	Krishnarajpet	Krishnarajpet	Mandya	Mandya	Karnataka	Karnataka	12.6662	76.4877	25946
1265811	Kudachi	कुडची	Belgaum	Belgaum	Karnataka	Karnataka	16.6278	74.8541	23154
1265795	Kudligi	Kudligi	Vijayanagar	Vijayanagar	Karnataka	Karnataka	14.9050	76.3853	26680
1265682	Kumbalgod	Kumbalgod	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	12.8791	77.4464	10178
1265646	Kumsi	Kumsi	Shimoga	Shimoga	Karnataka	Karnataka	14.0546	75.3999	6468
1265645	Kumta	कुम्ता	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	14.4285	74.4189	36719
1273834	Kundapura	Kundapura	Udupi	Udupi	Karnataka	Karnataka	13.6313	74.6902	30444
1265607	Kundgol	कुंदगोल	Dharwad	Dharwad	Karnataka	Karnataka	15.2561	75.2473	18726
1265591	Kunigal	कुणिगल	Tumkur	Tumkur	Karnataka	Karnataka	13.0232	77.0252	34155
10896932	Kurgahalli	Kurgahalli	Mysore	Mysore	Karnataka	Karnataka	12.3546	76.5767	7065
1265515	Kurgunta	Kurgunta	Gulbarga	Gulbarga	Karnataka	Karnataka	17.1932	77.3577	8682
10973824	Kurikuppi	Kurikuppi	Ballari	Ballari	Karnataka	Karnataka	15.2176	76.6487	22560
1265451	Kushalnagar	Kushalnagar	Kodagu	Kodagu	Karnataka	Karnataka	12.4580	75.9590	15326
1265446	Kushtagi	Kushtagi	Koppal	Koppal	Karnataka	Karnataka	15.7562	76.1911	24878
1265201	Lakshmeshwar	Lakshmeshwar	Gadag	Gadag	Karnataka	Karnataka	15.1269	75.4694	36754
1264890	Lingsugur	Lingsugur	Raichur	Raichur	Karnataka	Karnataka	16.1588	76.5217	35411
1264792	Londa	Londa	Belgaum	Belgaum	Karnataka	Karnataka	15.4691	74.5191	6131
10941132	Machai	Machai	Belgaum	Belgaum	Karnataka	Karnataka	15.7926	74.4841	18073
6695500	Madanayakahalli	Madanayakahalli	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	13.0587	77.4621	12563
1264592	Maddur	Maddur	Mandya	Mandya	Karnataka	Karnataka	12.5828	77.0429	28754
1264553	Madhugiri	मधुगिरि	Tumkur	Tumkur	Karnataka	Karnataka	13.6603	77.2124	29159
1264540	Madikeri	Madikeri	Kodagu	Kodagu	Karnataka	Karnataka	12.4260	75.7382	33540
1264514	Magadi	Magadi	Ramanagara	Ramanagara	Karnataka	Karnataka	12.9571	77.2237	27605
1264457	Mahalingpur	Mahalingpur	Bagalkot	Bagalkot	Karnataka	Karnataka	16.3888	75.1087	36055
1264136	Malavalli	Malavalli	Mandya	Mandya	Karnataka	Karnataka	12.3856	77.0605	38129
1264037	Malpe	Malpe	Udupi	Udupi	Karnataka	Karnataka	13.3496	74.7039	23496
1264010	Malur	Malur	Kolar	Kolar	Karnataka	Karnataka	13.0032	77.9380	40050
1263814	Mandya	मंड्या	Mandya	Mandya	Karnataka	Karnataka	12.5223	76.8975	137358
1263780	Mangaluru	मंगळूर	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.9172	74.8560	499487
10846344	Manjanadi	Manjanadi	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.7828	74.8979	10401
1263594	Manvi	Manvi	Raichur	Raichur	Karnataka	Karnataka	15.9913	77.0503	46465
13353456	Maragondahalli	Maragondahalli	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	12.8338	77.6557	8824
10883718	Mathadahatti	Mathadahatti	Chitradurga	Chitradurga	Karnataka	Karnataka	14.2393	76.3793	5884
1263257	Mayakonda	Mayakonda	Davanagere	Davanagere	Karnataka	Karnataka	14.2889	76.0831	6445
10883966	Molakalumuru	Molakalumuru	Chitradurga	Chitradurga	Karnataka	Karnataka	14.7178	76.7468	15797
10979628	Mudabettu	Mudabettu	Udupi	Udupi	Karnataka	Karnataka	13.2678	74.7481	5018
12719976	Mudalgi	Mudalgi	Belgaum	Belgaum	Karnataka	Karnataka	16.3368	74.9677	29128
1262672	Mudbidri	Mudbidri	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	13.0665	74.9952	30632
1262669	Muddebihal	Muddebihal	Bijapur	Bijapur	Karnataka	Karnataka	16.3378	76.1317	34217
1262664	Mudgal	मिद्गल	Raichur	Raichur	Karnataka	Karnataka	16.0119	76.4420	22731
1262658	Mudgere	Mudgere	Chikmagalur	Chikmagalur	Karnataka	Karnataka	13.1335	75.6416	9677
1262663	Mudhol	मुधोल	Bagalkot	Bagalkot	Karnataka	Karnataka	16.3335	75.2831	52199
13353446	Muduperar	Muduperar	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.9733	74.9378	5686
1262562	Mulbagal	Mulbagal	Kolar	Kolar	Karnataka	Karnataka	13.1635	78.3935	57276
1262553	Mulgund	Mulgund	Gadag	Gadag	Karnataka	Karnataka	15.2807	75.5213	18928
1262546	Mulki	Mulki	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	13.0910	74.7935	17274
13353445	Mulur	Mulur	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.9398	74.9276	5445
1262516	Mundargi	मुन्दर्गी	Gadag	Gadag	Karnataka	Karnataka	15.2068	75.8839	24919
1262510	Mundgod	मुंडगोड	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	14.9714	75.0366	18866
1262469	Munirabad	Munirabad	Koppal	Koppal	Karnataka	Karnataka	15.3093	76.3383	8672
10877293	Munnuru	Munnuru	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.8616	75.0186	8864
10975865	Mutge	Mutge	Belgaum	Belgaum	Karnataka	Karnataka	15.8656	74.5918	7561
1262321	Mysuru	मैसूर	Mysore	Mysore	Karnataka	Karnataka	12.2979	76.6393	920550
1262266	Nagamangala	Nagamangala	Mandya	Mandya	Karnataka	Karnataka	12.8194	76.7546	17776
1261974	Nandgad	Nandgad	Belgaum	Belgaum	Karnataka	Karnataka	15.5775	74.5690	8837
1261910	Nanjangud	Nanjangud	Mysore	Mysore	Karnataka	Karnataka	12.1176	76.6840	50598
1261847	Narasimharajapura	Narasimharajapura	Chikmagalur	Chikmagalur	Karnataka	Karnataka	13.6107	75.5120	7775
1261810	Naregal	Naregal	Gadag	Gadag	Karnataka	Karnataka	15.5732	75.8080	17403
1261800	Nargund	नरगुंद	Gadag	Gadag	Karnataka	Karnataka	15.7230	75.3867	36291
1261667	Navalgund	Navalgund	Dharwad	Dharwad	Karnataka	Karnataka	15.5588	75.3530	24613
8224226	Navoor	Navoor	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.8910	75.0848	5365
1261539	Nelamangala	Nelamangala	Bangalore Rural	Bangalore Rural	Karnataka	Karnataka	13.0998	77.3936	37232
1261107	Nyamti	Nyamti	Davanagere	Davanagere	Karnataka	Karnataka	14.1487	75.5764	10338
1260014	Pavugada	Pavugada	Tumkur	Tumkur	Karnataka	Karnataka	14.0995	77.2802	32063
10941133	Piranvadi	Piranvadi	Belgaum	Belgaum	Karnataka	Karnataka	15.8020	74.4801	17874
1259535	Piriyapatna	Piriyapatna	Mysore	Mysore	Karnataka	Karnataka	12.3350	76.1007	16685
1259412	Ponnampet	Ponnampet	Kodagu	Kodagu	Karnataka	Karnataka	12.1447	75.9451	6117
1259124	Puttur	Puttur	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.7598	75.2017	53331
1259083	Rabkavi	Rabkavi	Bagalkot	Bagalkot	Karnataka	Karnataka	16.4757	75.1106	73835
8740018	Rabkavi-Banhatti	Rabkavi-Banhatti	Bagalkot	Bagalkot	Karnataka	Karnataka	16.4700	75.1200	77004
1259012	Raichur	Raichur	Raichur	Raichur	Karnataka	Karnataka	16.2055	77.3557	234073
1258704	Ramdurg	Ramdurg	Belgaum	Belgaum	Karnataka	Karnataka	15.9458	75.2978	34800
1258474	Ranebennur	Ranebennur	Haveri	Haveri	Karnataka	Karnataka	14.6224	75.6295	106406
1258278	Raybag	Raybag	Belgaum	Belgaum	Karnataka	Karnataka	16.4918	74.7739	18736
1258109	Robertsonpet	रॉबर्टसनपेट	Kolar	Kolar	Karnataka	Karnataka	12.9563	78.2754	162230
1258061	Ron	Ron	Gadag	Gadag	Karnataka	Karnataka	15.6994	75.7341	23311
1257895	Sadalgi	Sadalgi	Belgaum	Belgaum	Karnataka	Karnataka	16.5587	74.5321	23790
1257851	Sagar	Sagar	Shimoga	Shimoga	Karnataka	Karnataka	14.1650	75.0290	54550
10459443	Saidapur	Saidapur	Yadgir	Yadgir	Karnataka	Karnataka	16.5644	77.2649	5432
13353447	Sajipanadu	Sajipanadu	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.8540	74.9957	5847
1257698	Sakleshpur	Sakleshpur	Hassan	Hassan	Karnataka	Karnataka	12.9412	75.7847	24931
13353461	Saligram	Saligram	Udupi	Udupi	Karnataka	Karnataka	13.4991	74.7094	15123
1257531	Sambre	Sambre	Belgaum	Belgaum	Karnataka	Karnataka	15.8700	74.6114	13159
1257456	Sandur	Sandur	Ballari	Ballari	Karnataka	Karnataka	15.0861	76.5469	37431
1257369	Sankeshwar	Sankeshwar	Belgaum	Belgaum	Karnataka	Karnataka	16.2565	74.4819	34637
10846248	Sanuru	Sanuru	Udupi	Udupi	Karnataka	Karnataka	13.1747	74.9917	6881
1257178	Sargur	Sargur	Mysore	Mysore	Karnataka	Karnataka	11.9997	76.3961	11425
1257161	Sarjapur	Sarjapur	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	12.8598	77.7866	11807
10888572	Satyamangala	Satyamangala	Hassan	Hassan	Karnataka	Karnataka	13.0193	76.1243	18002
1256983	Saundatti	Saundatti	Belgaum	Belgaum	Karnataka	Karnataka	15.7661	75.1178	41215
1256967	Savanur	Savanur	Haveri	Haveri	Karnataka	Karnataka	14.9733	75.3372	40567
1256814	Sedam	सेडम	Gulbarga	Gulbarga	Karnataka	Karnataka	17.1786	77.2900	39341
1256759	Shahabad	Shahabad	Gulbarga	Gulbarga	Karnataka	Karnataka	17.1307	76.9436	52952
1256722	Shahpur	Shahpur	Yadgir	Yadgir	Karnataka	Karnataka	16.6960	76.8422	53366
13353462	Shaktinagar	Shaktinagar	Raichur	Raichur	Karnataka	Karnataka	16.3649	77.3586	17088
1256539	Shiggaon	Shiggaon	Haveri	Haveri	Karnataka	Karnataka	14.9905	75.2250	28207
1256537	Shikaripura	Shikaripura	Shimoga	Shimoga	Karnataka	Karnataka	14.2698	75.3564	36015
1256483	Shirhatti	Shirhatti	Gadag	Gadag	Karnataka	Karnataka	15.2335	75.5800	17610
1256515	Shivamogga	शिमोगा	Shimoga	Shimoga	Karnataka	Karnataka	13.9316	75.5679	322650
1256431	Shorapur	Shorapur	Yadgir	Yadgir	Karnataka	Karnataka	16.5210	76.7574	51398
1256421	Shrirangapattana	Shrirangapattana	Mandya	Mandya	Karnataka	Karnataka	12.4226	76.6844	25061
1256385	Siddapur	Siddapur	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	14.3432	74.8940	14769
1256363	Sidlaghatta	शिदलाघट्टा	Chikkaballapur	Chikkaballapur	Karnataka	Karnataka	13.3890	77.8644	51159
1256214	Sindgi	Sindgi	Bijapur	Bijapur	Karnataka	Karnataka	16.9188	76.2337	37226
1256207	Sindhnur	Sindhnur	Raichur	Raichur	Karnataka	Karnataka	15.7698	76.7558	75837
1256104	Sira	Sira	Tumkur	Tumkur	Karnataka	Karnataka	13.7416	76.9043	57928
1256100	Siralkoppa	Siralkoppa	Shimoga	Shimoga	Karnataka	Karnataka	14.3807	75.2501	16864
1256047	Sirsi	शिरसि	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	14.6207	74.8355	62882
1256029	Siruguppa	Siruguppa	Ballari	Ballari	Karnataka	Karnataka	15.6300	76.8922	52492
1255823	Someshwar	Someshwar	Udupi	Udupi	Karnataka	Karnataka	13.4911	75.0665	22137
1255811	Somvarpet	Somvarpet	Kodagu	Kodagu	Karnataka	Karnataka	12.5970	75.8496	7227
1255713	Sorab	Sorab	Shimoga	Shimoga	Karnataka	Karnataka	14.3814	75.0918	11332
1256428	Sravana Belgola	Sravana Belgola	Hassan	Hassan	Karnataka	Karnataka	12.8574	76.4889	6485
1255631	Srinivaspur	Srinivaspur	Kolar	Kolar	Karnataka	Karnataka	13.3391	78.2117	26793
13353458	Srirampura	Srirampura	Mysore	Mysore	Karnataka	Karnataka	12.2549	76.6215	11234
10975920	Sulebhavi	Sulebhavi	Belgaum	Belgaum	Karnataka	Karnataka	15.8957	74.6549	8503
1255505	Sulibele	Sulibele	Bangalore Rural	Bangalore Rural	Karnataka	Karnataka	13.1844	77.8014	9587
1255482	Sullya	सुल्लिया	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.5610	75.3874	19958
1255122	Talikota	Talikota	Bijapur	Bijapur	Karnataka	Karnataka	16.4731	76.3109	31693
10846189	Talipadi	Talipadi	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	13.0665	74.8543	7237
1254880	Tarikere	Tarikere	Chikmagalur	Chikmagalur	Karnataka	Karnataka	13.7095	75.8138	37848
1254795	Tekkalakote	Tekkalakote	Ballari	Ballari	Karnataka	Karnataka	15.5344	76.8770	26224
1254727	Terdal	Terdal	Bagalkot	Bagalkot	Karnataka	Karnataka	16.4938	75.0467	26411
1254420	Tiptur	Tiptur	Tumkur	Tumkur	Karnataka	Karnataka	13.2563	76.4777	60957
1254396	Tirthahalli	Tirthahalli	Shimoga	Shimoga	Karnataka	Karnataka	13.6883	75.2455	15422
1254374	Tirumakudal Narsipur	Tirumakudal Narsipur	Mysore	Mysore	Karnataka	Karnataka	12.2121	76.9018	9980
1254089	Tumkur	Tumkur	Tumkur	Tumkur	Karnataka	Karnataka	13.3414	77.1022	307359
1254025	Turuvekere	तुरुवेकेरे	Tumkur	Tumkur	Karnataka	Karnataka	13.1637	76.6664	14194
1253950	Udiyavara	Udiyavara	Udupi	Udupi	Karnataka	Karnataka	13.3025	74.7387	11854
1253952	Udupi	उडुपी	Udupi	Udupi	Karnataka	Karnataka	13.3347	74.7462	165000
1253888	Ullal	Ullal	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.8057	74.8606	59116
1253718	Uppinangadi	Uppinangadi	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.8364	75.2461	7813
10973773	Vaddu	Vaddu	Ballari	Ballari	Karnataka	Karnataka	15.1866	76.6311	12453
10845957	Varamballi	Varamballi	Udupi	Udupi	Karnataka	Karnataka	13.3640	74.7626	6809
13353450	Venkatapura	Venkatapura	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	14.0321	74.5333	6928
1275701	Vijayapura	बिजापुरम्	Bijapur	Bijapur	Karnataka	Karnataka	16.8244	75.7154	327427
1462711	Vijayapura	विजयपुरा	Bangalore Rural	Bangalore Rural	Karnataka	Karnataka	13.2972	77.8018	34866
1253132	Virajpet	Virajpet	Kodagu	Kodagu	Karnataka	Karnataka	12.1964	75.8051	17246
1253087	Vittal	Vittal	Dakshina Kannada	Dakshina Kannada	Karnataka	Karnataka	12.7632	75.0990	17618
1253041	Wadi	Wadi	Gulbarga	Gulbarga	Karnataka	Karnataka	17.0518	76.9905	37988
1252822	Yadgir	यादगिर	Yadgir	Yadgir	Karnataka	Karnataka	16.7701	77.1376	74294
1252758	Yelahanka	यलहंक	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	13.1007	77.5963	116447
1252756	Yelandur	Yelandur	Chamrajnagar	Chamrajnagar	Karnataka	Karnataka	12.0463	77.0303	8901""",
        """1252753	Yelbarga	Yelbarga	Koppal	Koppal	Karnataka	Karnataka	15.6154	76.0118	14814
1252744	Yellapur	Yellapur	Uttar Kannada	Uttar Kannada	Karnataka	Karnataka	14.9637	74.7093	20452
10975846	Yelur	Yelur	Belgaum	Belgaum	Karnataka	Karnataka	15.7816	74.5182	11850
6695465	koppana Agrahara	koppana Agrahara	Bangalore Urban	Bangalore Urban	Karnataka	Karnataka	12.8551	77.6671	20622
13353572	Abdu Rahiman Nagar	Abdu Rahiman Nagar	Malappuram	Malappuram	Kerala	Kerala	11.0698	75.9388	41993
11501709	Adanattutekkumuri Kizhakku	Adanattutekkumuri Kizhakku	Kollam	Kollam	Kerala	Kerala	9.0791	76.5137	22250
11463005	Adatt	Adatt	Thrissur District	Thrissur District	Kerala	Kerala	10.5440	76.1423	5721
11502176	Adichanallur	Adichanallur	Kollam	Kollam	Kerala	Kerala	8.8805	76.7156	27240
1279323	Adur	Adur	Pattanamtitta	Pattanamtitta	Kerala	Kerala	9.1560	76.7319	29652
11463051	Akathiyur	Akathiyur	Thrissur District	Thrissur District	Kerala	Kerala	10.6809	76.0942	5847
13353478	Ala	Ala	Thrissur District	Thrissur District	Kerala	Kerala	10.2535	76.1857	10493
11184118	Alangad	Alangad	Ernakulam	Ernakulam	Kerala	Kerala	10.1019	76.2910	47329
11462864	Alankod	Alankod	Malappuram	Malappuram	Kerala	Kerala	10.7460	76.0348	33918
1278985	Alappuzha	Alappuzha	Alappuzha	Alappuzha	Kerala	Kerala	9.4900	76.3264	240991
1279053	Alattur	Alattur	Palakkad district	Palakkad district	Kerala	Kerala	10.6500	76.5333	26720
11463700	Alengad	Alengad	Ernakulam	Ernakulam	Kerala	Kerala	10.1190	76.3023	47329
11462933	Alur	Alur	Thrissur District	Thrissur District	Kerala	Kerala	10.6030	76.0961	9807
7279600	Aluva	अलुवा	Ernakulam	Ernakulam	Kerala	Kerala	10.1076	76.3516	24108
1278941	Alwaye	Alwaye	Ernakulam	Ernakulam	Kerala	Kerala	10.1065	76.3548	23703
11463522	Amballur	Amballur	Thrissur District	Thrissur District	Kerala	Kerala	10.4343	76.2634	29341
11477658	Ambikapuram	Ambikapuram	Palakkad district	Palakkad district	Kerala	Kerala	10.7939	76.6530	28592
13353529	Ancharakandy	Ancharakandy	Kannur	Kannur	Kerala	Kerala	11.8841	75.4850	23030
1278602	Angamali	Angamali	Ernakulam	Ernakulam	Kerala	Kerala	10.1905	76.3879	34399
8443026	Anjur	Anjur	Thrissur District	Thrissur District	Kerala	Kerala	10.5917	76.1545	10860
13353473	Anthicad	Anthicad	Thrissur District	Thrissur District	Kerala	Kerala	10.4584	76.1215	9826
13353528	Ariyallur	Ariyallur	Malappuram	Malappuram	Kerala	Kerala	11.0833	75.8490	22558
10628607	Aroor	अरूर	Alappuzha	Alappuzha	Kerala	Kerala	9.8694	76.3050	39214
1278345	Arukutti	Arukutti	Alappuzha	Alappuzha	Kerala	Kerala	9.8667	76.3500	17944
13353569	Athiyannur	Athiyannur	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.3930	77.0637	40712
13353545	Atholi	Atholi	Kozhikode	Kozhikode	Kerala	Kerala	11.3885	75.7597	28213
1278176	Attingal	अत्तिनगल	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.6961	76.8151	37346
11463028	Avanur	Avanur	Thrissur District	Thrissur District	Kerala	Kerala	10.6024	76.1752	7879
13353489	Avinissery	Avinissery	Thrissur District	Thrissur District	Kerala	Kerala	10.4699	76.2301	13983
11501853	Ayanavelikulangara Vadakku	Ayanavelikulangara Vadakku	Kollam	Kollam	Kerala	Kerala	9.0430	76.5230	24268
10924994	Ayancheri	Ayancheri	Kozhikode	Kozhikode	Kerala	Kerala	11.6261	75.6743	26293
7576656	Aymanam	Aymanam	Kottayam	Kottayam	Kerala	Kerala	9.6068	76.5006	34470
1253500	Azhikkal	Azhikkal	Kannur	Kannur	Kerala	Kerala	11.9404	75.3051	8117
8441383	Azhikkod	Azhikkod	Kannur	Kannur	Kerala	Kerala	11.9199	75.3355	25195
10924927	Azhiyur	Azhiyur	Kozhikode	Kozhikode	Kerala	Kerala	11.6935	75.5601	30023
13353542	Azhoor	Azhoor	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.6441	76.7990	27390
1278023	Badagara	वटकरा	Kozhikode	Kozhikode	Kerala	Kerala	11.5978	75.5814	76493
1277505	Balussheri	Balussheri	Kozhikode	Kozhikode	Kerala	Kerala	11.4474	75.8294	27363
10846524	Bangramanjeshvara	Bangramanjeshvara	Kasaragod District	Kasaragod District	Kerala	Kerala	12.7089	74.8947	5791
10877877	Bare	Bare	Kasaragod District	Kasaragod District	Kerala	Kerala	12.4460	75.0420	12804
1276378	Beypore	बेपुर	Kozhikode	Kozhikode	Kerala	Kerala	11.1715	75.8061	70751
11501661	Bharanikavu Tekku	Bharanikavu Tekku	Alappuzha	Alappuzha	Kerala	Kerala	9.1849	76.5608	15922
11462949	Brahmakulam	Brahmakulam	Thrissur District	Thrissur District	Kerala	Kerala	10.5815	76.0693	14390
10910227	Chalakilakakara	Chalakilakakara	Kannur	Kannur	Kerala	Kerala	11.8540	75.4387	17088
10877830	Chammanad	Chammanad	Kasaragod District	Kasaragod District	Kerala	Kerala	12.4802	75.0073	14323
1274664	Changanacheri	Changanacheri	Kottayam	Kottayam	Kerala	Kerala	9.4420	76.5360	51430
1274466	Chavara	Chavara	Kollam	Kollam	Kerala	Kerala	8.9673	76.5419	42655
10924961	Chekkiad	Chekkiad	Kozhikode	Kozhikode	Kerala	Kerala	11.7173	75.6419	24246
1274450	Chelakara	Chelakara	Thrissur District	Thrissur District	Kerala	Kerala	10.6929	76.3439	8936
11463867	Chelamartam	Chelamartam	Ernakulam	Ernakulam	Kerala	Kerala	10.1371	76.4570	16844
13353555	Chelambra	Chelambra	Malappuram	Malappuram	Kerala	Kerala	11.1509	75.8719	34149
10910247	Chelora	Chelora	Kannur	Kannur	Kerala	Kerala	11.8949	75.4396	20952
10925345	Chemancheri	Chemancheri	Kozhikode	Kozhikode	Kerala	Kerala	11.4048	75.7236	34819
8181689	Chendamangalam	Chendamangalam	Ernakulam	Ernakulam	Kerala	Kerala	10.1632	76.2346	29326
13353503	Chendrappini	Chendrappini	Thrissur District	Thrissur District	Kerala	Kerala	10.3555	76.1282	16404
11500776	Chengalam	Chengalam	Kottayam	Kottayam	Kerala	Kerala	9.5966	76.4678	16111
11463796	Chengamanad	Chengamanad	Ernakulam	Ernakulam	Kerala	Kerala	10.1541	76.3416	29576
1274428	Chengannur	Chengannur	Alappuzha	Alappuzha	Kerala	Kerala	9.3157	76.6151	25043
11184818	Chennithala	Chennithala	Alappuzha	Alappuzha	Kerala	Kerala	9.2808	76.5185	12360
10792592	Cheppad	Cheppad	Alappuzha	Alappuzha	Kerala	Kerala	9.2346	76.4733	20052
11463731	Cheranellur	Cheranellur	Ernakulam	Ernakulam	Kerala	Kerala	10.0543	76.2896	30594
10930087	Cheriyamundam	Cheriyamundam	Malappuram	Malappuram	Kerala	Kerala	10.9476	75.9564	31212
13353470	Cherpu	Cherpu	Thrissur District	Thrissur District	Kerala	Kerala	10.4313	76.1990	7864
10792588	Cherthala	चेर्तला	Alappuzha	Alappuzha	Kerala	Kerala	9.6844	76.3356	45827
13353549	Cherukavu	Cherukavu	Malappuram	Malappuram	Kerala	Kerala	11.1731	75.9086	30126
10910167	Cherukunnu	Cherukunnu	Kannur	Kannur	Kerala	Kerala	11.9956	75.2872	16111
1274402	Cheruthuruthi	Cheruthuruthi	Thrissur District	Thrissur District	Kerala	Kerala	10.7457	76.2745	13828
13353585	Cheruvannur	Cheruvannur	Kozhikode	Kozhikode	Kerala	Kerala	11.1903	75.8283	61614
1274468	Chetwayi	Chetwayi	Thrissur District	Thrissur District	Kerala	Kerala	10.5289	76.0479	38011
13353502	Chevvoor	Chevvoor	Thrissur District	Thrissur District	Kerala	Kerala	10.4586	76.2088	16086
13353496	Chingoli	Chingoli	Alappuzha	Alappuzha	Kerala	Kerala	9.2503	76.4520	14981
10910176	Chirakkal	Chirakkal	Kannur	Kannur	Kerala	Kerala	11.9126	75.3610	45601
11463053	Chiramanangad	Chiramanangad	Thrissur District	Thrissur District	Kerala	Kerala	10.6905	76.1177	11060
11463037	Chiranellur	Chiranellur	Thrissur District	Thrissur District	Kerala	Kerala	10.6323	76.1405	10145
11463084	Chittanda	Chittanda	Thrissur District	Thrissur District	Kerala	Kerala	10.6771	76.2105	5936
11463008	Chittilapilli	Chittilapilli	Thrissur District	Thrissur District	Kerala	Kerala	10.5657	76.1527	6988
1274032	Chittur	Chittur	Palakkad district	Palakkad district	Kerala	Kerala	10.6997	76.7471	32298
13353575	Choornikkara	Choornikkara	Ernakulam	Ernakulam	Kerala	Kerala	10.0879	76.3411	43207
10924889	Chorod	Chorod	Kozhikode	Kozhikode	Kerala	Kerala	11.6277	75.5915	38245
11184845	Chottanikkara	Chottanikkara	Ernakulam	Ernakulam	Kerala	Kerala	9.9364	76.3811	9308
13353495	Chowwara	Chowwara	Ernakulam	Ernakulam	Kerala	Kerala	10.1271	76.3871	14933
11463021	Chulissheri	Chulissheri	Thrissur District	Thrissur District	Kerala	Kerala	10.5908	76.1899	5441
11462929	Chundal	Chundal	Thrissur District	Thrissur District	Kerala	Kerala	10.6240	76.0921	12502
11462400	Desamangalam	Desamangalam	Thrissur District	Thrissur District	Kerala	Kerala	10.7549	76.2321	8355
1272856	Dharmadam	Dharmadam	Kannur	Kannur	Kerala	Kerala	11.7754	75.4646	30804
10924919	Edaccheri	Edaccheri	Kozhikode	Kozhikode	Kerala	Kerala	11.6818	75.6248	26819
11185177	Edakkalathur	Edakkalathur	Thrissur District	Thrissur District	Kerala	Kerala	10.5932	76.1232	8039
10933952	Edakkazhiyur	Edakkazhiyur	Thrissur District	Thrissur District	Kerala	Kerala	10.6228	75.9965	17335
13353486	Edakkode	Edakkode	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.6807	76.8519	12994
1272109	Edappal	Edappal	Malappuram	Malappuram	Kerala	Kerala	10.7834	76.0079	32550
11463772	Edattala	Edattala	Ernakulam	Ernakulam	Kerala	Kerala	10.0564	76.3845	77811
8442947	Edattirutti	Edattirutti	Thrissur District	Thrissur District	Kerala	Kerala	10.3640	76.1737	12921
11502206	Edavai	Edavai	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.7645	76.6885	25994
11185179	Edavilangu	Edavilangu	Thrissur District	Thrissur District	Kerala	Kerala	10.2403	76.1710	20363
11185182	Elamkunnapuzha	Elamkunnapuzha	Ernakulam	Ernakulam	Kerala	Kerala	10.0267	76.2223	26997
13353554	Elampalloor	Elampalloor	Kollam	Kollam	Kerala	Kerala	8.9558	76.6739	33959
11463012	Elavalli	Elavalli	Thrissur District	Thrissur District	Kerala	Kerala	10.5660	76.0912	12819
10910205	Elayavur	Elayavur	Kannur	Kannur	Kerala	Kerala	11.8892	75.4124	33853
1272052	Elur	Elur	Ernakulam	Ernakulam	Kerala	Kerala	10.0667	76.2833	31468
11463347	Enkakad	Enkakad	Thrissur District	Thrissur District	Kerala	Kerala	10.6576	76.2559	9584
10924923	Eramala	Eramala	Kozhikode	Kozhikode	Kerala	Kerala	11.6859	75.5910	34658
10922741	Erannoli	Erannoli	Kannur	Kannur	Kerala	Kerala	11.7691	75.5177	25818
1272022	Erattupetta	Erattupetta	Kottayam	Kottayam	Kerala	Kerala	9.6875	76.7789	34814
10925004	Eravattur	Eravattur	Kozhikode	Kozhikode	Kerala	Kerala	11.5801	75.7384	17016
10922739	Eruvatti	Eruvatti	Kannur	Kannur	Kerala	Kerala	11.8062	75.5302	16905
10376566	Ettumanoor	Ettumanoor	Kottayam	Kottayam	Kerala	Kerala	9.6700	76.5700	26993
1271982	Ettumanur	Ettumanur	Kottayam	Kottayam	Kerala	Kerala	9.6690	76.5592	40438
11463049	Eyyal	Eyyal	Thrissur District	Thrissur District	Kerala	Kerala	10.6555	76.1174	6727
13353514	Ezhome	Ezhome	Kannur	Kannur	Kerala	Kerala	12.0300	75.2819	19261
13353544	Ezhupunna	Ezhupunna	Alappuzha	Alappuzha	Kerala	Kerala	9.8211	76.2998	27528
1271888	Ferokh	Ferokh	Kozhikode	Kozhikode	Kerala	Kerala	11.1799	75.8414	32122
1270603	Guruvayur	Guruvayur	Thrissur District	Thrissur District	Kerala	Kerala	10.5943	76.0411	21416
1270335	Haripad	Haripad	Alappuzha	Alappuzha	Kerala	Kerala	9.2836	76.4552	15588
10929640	Icchannur	Icchannur	Kozhikode	Kozhikode	Kerala	Kerala	11.3615	75.7782	40697
1269811	Idukki	Idukki	Idukki	Idukki	Kerala	Kerala	9.8500	76.9667	11248
11499877	Iramallur	Iramallur	Ernakulam	Ernakulam	Kerala	Kerala	10.0619	76.5717	33829
1269696	Irikkur	Irikkur	Kannur	Kannur	Kerala	Kerala	11.9867	75.5501	13820
11462193	Irimbiliyam	Irimbiliyam	Malappuram	Malappuram	Kerala	Kerala	10.8624	76.0922	30635
1269694	Iringal	Iringal	Kozhikode	Kozhikode	Kerala	Kerala	11.5593	75.6166	25894
11462924	Iringappuram	Iringappuram	Thrissur District	Thrissur District	Kerala	Kerala	10.6103	76.0525	12343
1269693	Irinjalakuda	Irinjalakuda	Thrissur District	Thrissur District	Kerala	Kerala	10.3424	76.2112	29208
10910231	Iriveri	Iriveri	Kannur	Kannur	Kerala	Kerala	11.8559	75.4736	17231
11189027	Iroopara	Iroopara	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.6075	76.9149	23113
13353513	Kadachira	Kadachira	Kannur	Kannur	Kerala	Kerala	11.8369	75.4490	18979
10628608	Kadakkavoor	Kadakkavoor	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.6792	76.7671	25362
11463106	Kadamakudi	Kadamakudi	Ernakulam	Ernakulam	Kerala	Kerala	10.0642	76.2456	16295
13353476	Kadannappalli	Kadannappalli	Kannur	Kannur	Kerala	Kerala	12.1000	75.2762	10430
1268678	Kadikkad	Kadikkad	Thrissur District	Thrissur District	Kerala	Kerala	10.6705	75.9797	19147
11463715	Kadungalur	Kadungalur	Ernakulam	Ernakulam	Kerala	Kerala	10.0948	76.3211	39666
11185507	Kainoor	Kainoor	Thrissur District	Thrissur District	Kerala	Kerala	10.4991	76.2794	7344
13353557	Kaipamangalam	Kaipamangalam	Thrissur District	Thrissur District	Kerala	Kerala	10.3350	76.1392	35626
11463027	Kaiparamba	Kaiparamba	Thrissur District	Thrissur District	Kerala	Kerala	10.6083	76.1390	7179
11073561	Kakkanad	Kakkanad	Ernakulam	Ernakulam	Kerala	Kerala	10.0164	76.3417	25531
13353574	Kakkodi	Kakkodi	Kozhikode	Kozhikode	Kerala	Kerala	11.3197	75.8015	42866
11462062	Kaladi	Kaladi	Malappuram	Malappuram	Kerala	Kerala	10.8194	76.0064	25872
10629189	Kalavoor	Kalavoor	Alappuzha	Alappuzha	Kerala	Kerala	9.5705	76.3276	29564
11501867	Kalleribhagam	Kalleribhagam	Kollam	Kollam	Kerala	Kerala	9.0540	76.5580	21723
11463538	Kallettumkara	Kallettumkara	Thrissur District	Thrissur District	Kerala	Kerala	10.3439	76.2681	7097
10910181	Kalliyassheri	Kalliyassheri	Kannur	Kannur	Kerala	Kerala	11.9755	75.3645	31122
13353570	Kalliyoor	Kalliyoor	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.4313	77.0129	40816
11463832	Kallur Tekkumuri	Kallur Tekkumuri	Thrissur District	Thrissur District	Kerala	Kerala	10.2401	76.3236	17480
11463563	Kallur Vadakummuri	Kallur Vadakummuri	Thrissur District	Thrissur District	Kerala	Kerala	10.2532	76.3281	25259
1268327	Kalpatta	कल्पेट्टा	Wayanad	Wayanad	Kerala	Kerala	11.6087	76.0834	31580
12501153	Kanayannur	Kanayannur	Ernakulam	Ernakulam	Kerala	Kerala	9.9667	76.2667	851406
13353516	Kandalloor	Kandalloor	Alappuzha	Alappuzha	Kerala	Kerala	9.1756	76.4713	19925
13353501	Kandamkunnu	Kandamkunnu	Kannur	Kannur	Kerala	Kerala	11.8695	75.5808	16025""",
        """11462935	Kandanissheri	Kandanissheri	Thrissur District	Thrissur District	Kerala	Kerala	10.5979	76.0758	14645
1268015	Kanhangad	Kanhangad	Kasaragod District	Kasaragod District	Kerala	Kerala	12.3081	75.1063	125564
13353500	Kanhirode	Kanhirode	Kannur	Kannur	Kerala	Kerala	11.9184	75.4645	15353
11463428	Kaniyarakod-Kizhakumuri	Kaniyarakod-Kizhakumuri	Thrissur District	Thrissur District	Kerala	Kerala	10.7441	76.4339	13236
13353515	Kanjiramkulam	Kanjiramkulam	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.3598	77.0525	19902
10910201	Kannadiparamba	Kannadiparamba	Kannur	Kannur	Kerala	Kerala	11.9372	75.4031	13677
13353532	Kannamangalam	Kannamangalam	Malappuram	Malappuram	Kerala	Kerala	11.0754	75.9852	41260
10910171	Kannapuram	Kannapuram	Kannur	Kannur	Kerala	Kerala	11.9843	75.3041	18459
1268010	Kannavam	Kannavam	Kannur	Kannur	Kerala	Kerala	11.8445	75.6627	8880
1274987	Kannur	कण्णुर	Kannur	Kannur	Kerala	Kerala	11.8675	75.3576	62836
11462947	Karakkad	Karakkad	Thrissur District	Thrissur District	Kerala	Kerala	10.5880	76.0388	39098
13353497	Karamuck	Karamuck	Thrissur District	Thrissur District	Kerala	Kerala	10.4842	76.1044	15129
11462884	Karikad	Karikad	Thrissur District	Thrissur District	Kerala	Kerala	10.7012	76.0679	13656
11463055	Kariyannur	Kariyannur	Thrissur District	Thrissur District	Kerala	Kerala	10.6808	76.1628	6363
11185601	Karthikappally	Karthikappally	Alappuzha	Alappuzha	Kerala	Kerala	9.2568	76.4487	19021
11463687	Karumalur	Karumalur	Ernakulam	Ernakulam	Kerala	Kerala	10.1329	76.2799	29805
1267657	Karungappalli	Karungappalli	Kollam	Kollam	Kerala	Kerala	9.1042	76.5370	25336
11502046	Karuva	Karuva	Kollam	Kollam	Kerala	Kerala	8.9500	76.5986	25432
13353526	Karuvanthuruthy	Karuvanthuruthy	Kozhikode	Kozhikode	Kerala	Kerala	11.1721	75.8226	21952
1267616	Kasaragod	Kasaragod	Kasaragod District	Kasaragod District	Kerala	Kerala	12.4984	74.9896	54172
8443025	Katavallur	Katavallur	Thrissur District	Thrissur District	Kerala	Kerala	10.7169	76.0695	12912
10922740	Katirur	Katirur	Kannur	Kannur	Kerala	Kerala	11.7849	75.5302	31087
8443021	Kattakampala	Kattakampala	Thrissur District	Thrissur District	Kerala	Kerala	10.6942	76.0336	11836
1267435	Kattanam	Kattanam	Alappuzha	Alappuzha	Kerala	Kerala	9.1761	76.5632	19764
11462028	Kattipparutti	Kattipparutti	Malappuram	Malappuram	Kerala	Kerala	10.8738	76.0535	40318
13353509	Kattur	Kattur	Thrissur District	Thrissur District	Kerala	Kerala	10.3732	76.1668	18017
1267360	Kayamkulam	Kayamkulam	Alappuzha	Alappuzha	Kerala	Kerala	9.1817	76.5009	68634
13353477	Keerikkad	Keerikkad	Alappuzha	Alappuzha	Kerala	Kerala	9.1772	76.4856	10465
10922727	Keevallur	Keevallur	Kannur	Kannur	Kerala	Kerala	11.8970	75.5310	20440
11189062	Kidarakulam	Kidarakulam	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.5669	76.9913	29624
11487291	Kilattingal	Kilattingal	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.6926	76.7933	15185
13353518	Killannur	Killannur	Thrissur District	Thrissur District	Kerala	Kerala	10.5992	76.2180	20339
1266452	Kizhake Chalakudi	Kizhake Chalakudi	Thrissur District	Thrissur District	Kerala	Kerala	10.3007	76.3376	49525
11463871	Kizhakkumbagam	Kizhakkumbagam	Ernakulam	Ernakulam	Kerala	Kerala	10.1315	76.4447	10791
10926303	Kizhariyur	Kizhariyur	Kozhikode	Kozhikode	Kerala	Kerala	11.4982	75.6807	15116
11452593	Kizhuparamba	Kizhuparamba	Malappuram	Malappuram	Kerala	Kerala	11.2526	76.0244	22062
13353464	Kizhuppillikkara	Kizhuppillikkara	Thrissur District	Thrissur District	Kerala	Kerala	10.3967	76.1407	5275
13353551	Kizhuvalam-Koonthalloor	Kizhuvalam-Koonthalloor	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.6625	76.8097	30770
1273874	Kochi	कोच्चि	Ernakulam	Ernakulam	Kerala	Kerala	9.9399	76.2602	633553
13353524	Kodamthuruth	Kodamthuruth	Alappuzha	Alappuzha	Kerala	Kerala	9.8006	76.3015	21295
13353469	Kodannur	Kodannur	Thrissur District	Thrissur District	Kerala	Kerala	10.4665	76.1842	7655
1266385	Kodungallur	Kodungallur	Thrissur District	Thrissur District	Kerala	Kerala	10.2326	76.1951	60190
11452749	Kodur	Kodur	Malappuram	Malappuram	Kerala	Kerala	11.0153	76.0701	45459
13353520	Koduvayur	Koduvayur	Palakkad district	Palakkad district	Kerala	Kerala	10.6867	76.6588	20703
11500733	Kokotamangalam South	Kokotamangalam South	Alappuzha	Alappuzha	Kerala	Kerala	9.6795	76.3589	17047
10910197	Kolaccheri	Kolaccheri	Kannur	Kannur	Kerala	Kerala	11.9763	75.4167	17095
10922793	Kolavallur	Kolavallur	Kannur	Kannur	Kerala	Kerala	11.7507	75.6199	19817
11463018	Kolazhi	Kolazhi	Thrissur District	Thrissur District	Kerala	Kerala	10.5724	76.2187	11540
1259091	Kollam	कोल्लम	Kollam	Kollam	Kerala	Kerala	8.8811	76.5847	367107
13353580	Komalapuram	Komalapuram	Alappuzha	Alappuzha	Kerala	Kerala	9.5419	76.3424	47126
1266200	Kondotty	Kondotty	Malappuram	Malappuram	Kerala	Kerala	11.1423	75.9657	28794
11185661	Koolimuttam	Koolimuttam	Thrissur District	Thrissur District	Kerala	Kerala	10.2862	76.1356	8823
11185666	Koovappady	Koovappady	Ernakulam	Ernakulam	Kerala	Kerala	10.1553	76.4854	29339
11463634	Koratti	Koratti	Thrissur District	Thrissur District	Kerala	Kerala	10.2660	76.3477	17618
1266031	Kotamangalam	Kotamangalam	Ernakulam	Ernakulam	Kerala	Kerala	10.0643	76.6284	38837
1265932	Kottakkal	Kottakkal	Malappuram	Malappuram	Kerala	Kerala	11.0009	76.0062	44382
11502085	Kottangara	Kottangara	Kollam	Kollam	Kerala	Kerala	8.9241	76.6467	44402
13353523	Kottappally	Kottappally	Kozhikode	Kozhikode	Kerala	Kerala	11.6127	75.6614	21169
11463057	Kottapuram	Kottapuram	Thrissur District	Thrissur District	Kerala	Kerala	10.6801	76.1939	6727
1265916	Kottarakara	Kottarakara	Kollam	Kollam	Kerala	Kerala	9.0036	76.7738	29788
1265910	Kottayam	Kottayam	Kannur	Kannur	Kerala	Kerala	11.8252	75.5478	19176
1265911	Kottayam	कोट्टयम्	Kottayam	Kottayam	Kerala	Kerala	9.5869	76.5213	55374
11463108	Kottuvalli	Kottuvalli	Ernakulam	Ernakulam	Kerala	Kerala	10.1112	76.2463	42922
1265896	Kovalam	Kovalam	Kerala	Kerala	Kerala	Kerala	8.3667	76.9967	6000
1259093	Koyilandy	Koyilandy	Kozhikode	Kozhikode	Kerala	Kerala	11.4381	75.6931	71873
1265875	Kozhancheri	Kozhancheri	Pattanamtitta	Pattanamtitta	Kerala	Kerala	9.3500	76.7000	12021
1265873	Kozhikode	कोलिक्कोट	Kozhikode	Kozhikode	Kerala	Kerala	11.2480	75.7804	550440
13353490	Kozhukkallur	Kozhukkallur	Kozhikode	Kozhikode	Kerala	Kerala	11.5146	75.7081	14007
13353474	Kozhukkully	Kozhukkully	Thrissur District	Thrissur District	Kerala	Kerala	10.5209	76.2780	9918
11501670	Krishnapuram	Krishnapuram	Alappuzha	Alappuzha	Kerala	Kerala	9.1521	76.5234	26705
10910251	Kudali	Kudali	Kannur	Kannur	Kerala	Kerala	11.9198	75.4722	15236
13353571	Kudappanakkunnu	Kudappanakkunnu	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.5514	76.9608	41583
11501703	Kulasekarapuram	Kulasekarapuram	Kollam	Kollam	Kerala	Kerala	9.0912	76.5303	26907
13353568	Kulathummal	Kulathummal	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.5073	77.0815	40448
11463086	Kumaranellur	Kumaranellur	Thrissur District	Thrissur District	Kerala	Kerala	10.6696	76.2475	7553
11484935	Kumarapuram	Kumarapuram	Alappuzha	Alappuzha	Kerala	Kerala	9.2708	76.4326	26943
10627510	Kumbalam	Kumbalam	Ernakulam	Ernakulam	Kerala	Kerala	9.9063	76.3113	29193
1265580	Kunnamangalam	Kunnamangalam	Kozhikode	Kozhikode	Kerala	Kerala	11.3046	75.8777	47396
1265579	Kunnamkulam	कुन्नम्कुलम्	Thrissur District	Thrissur District	Kerala	Kerala	10.6467	76.0670	63903
11463890	Kunnatnad	Kunnatnad	Ernakulam	Ernakulam	Kerala	Kerala	10.0429	76.4241	22881
10793684	Kunnumma	Kunnumma	Alappuzha	Alappuzha	Kerala	Kerala	9.3567	76.4134	14918
10925009	Kunnummal	Kunnummal	Kozhikode	Kozhikode	Kerala	Kerala	11.6832	75.7108	18031
13353482	Kurattissery	Kurattissery	Alappuzha	Alappuzha	Kerala	Kerala	9.3187	76.5282	11849
13353488	Kureekkad	Kureekkad	Ernakulam	Ernakulam	Kerala	Kerala	9.9298	76.3746	13348
13353512	Kurumathur	Kurumathur	Kannur	Kannur	Kerala	Kerala	12.0397	75.4114	18641
13353493	Kurumpilavu	Kurumpilavu	Thrissur District	Thrissur District	Kerala	Kerala	10.4110	76.1682	14329
10929715	Kuruvattur	Kuruvattur	Kozhikode	Kozhikode	Kerala	Kerala	11.3361	75.8351	34241
1265418	Kutiatodu	Kutiatodu	Alappuzha	Alappuzha	Kerala	Kerala	9.8000	76.3333	23669
10929437	Kuttali	Kuttali	Kozhikode	Kozhikode	Kerala	Kerala	11.5855	75.7666	11389
1265401	Kuttampuzha	Kuttampuzha	Ernakulam	Ernakulam	Kerala	Kerala	10.1503	76.7354	25436
10929727	Kuttikkattur	Kuttikkattur	Kozhikode	Kozhikode	Kerala	Kerala	11.2626	75.8796	25929
1265395	Kuttippuram	Kuttippuram	Malappuram	Malappuram	Kerala	Kerala	10.8425	76.0308	25750
1265394	Kuttuparamba	Kuttuparamba	Kannur	Kannur	Kerala	Kerala	11.8277	75.5659	29619
11462997	Kuttur	Kuttur	Thrissur District	Thrissur District	Kerala	Kerala	10.5586	76.1998	12179
10910262	Kuttyattur	Kuttyattur	Kannur	Kannur	Kerala	Kerala	11.9703	75.4878	13244
1265184	Lalam	Lalam	Kottayam	Kottayam	Kerala	Kerala	9.7167	76.7000	8571
13353491	Madayikonam	Madayikonam	Thrissur District	Thrissur District	Kerala	Kerala	10.3715	76.2254	14155
10877540	Madhuru	Madhuru	Kasaragod District	Kasaragod District	Kerala	Kerala	12.5398	75.0102	12685
1264403	Mahe	Mahe	Kerala	Kerala	Kerala	Kerala	11.7017	75.5347	41816
1264154	Malappuram	मलप्पुरम	Malappuram	Malappuram	Kerala	Kerala	11.0420	76.0815	101386
13353563	Malayinkeezhu	Malayinkeezhu	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.4902	77.0374	37350
13353466	Manakkody	Manakkody	Thrissur District	Thrissur District	Kerala	Kerala	10.4857	76.1697	7150
13353566	Manakunnam	Manakunnam	Ernakulam	Ernakulam	Kerala	Kerala	9.8857	76.3733	39538
13353508	Manalur	Manalur	Thrissur District	Thrissur District	Kerala	Kerala	10.4929	76.1027	17757
10922772	Manantheri	Manantheri	Kannur	Kannur	Kerala	Kerala	11.8408	75.6093	14667
13353467	Manavalassery	Manavalassery	Thrissur District	Thrissur District	Kerala	Kerala	10.3613	76.1724	7364
1263791	Mangalapadi	Mangalapadi	Kasaragod District	Kasaragod District	Kerala	Kerala	12.6687	74.9104	12790
13353511	Mangattidam	Mangattidam	Kannur	Kannur	Kerala	Kerala	11.8433	75.5437	18627
10910257	Maniyur	Maniyur	Kannur	Kannur	Kerala	Kerala	11.9529	75.4481	12681
10924880	Maniyur	Maniyur	Kozhikode	Kozhikode	Kerala	Kerala	11.5522	75.6503	21820
1263694	Manjeri	मंजेरी	Malappuram	Malappuram	Kerala	Kerala	11.1202	76.1200	97102
1263692	Manjeshvar	Manjeshvar	Kasaragod District	Kasaragod District	Kerala	Kerala	12.7129	74.8886	8927
11500804	Mannanchori	Mannanchori	Alappuzha	Alappuzha	Kerala	Kerala	9.5722	76.3525	32139
1263661	Mannarakkat	Mannarakkat	Palakkad district	Palakkad district	Kerala	Kerala	10.9922	76.4642	50921
11185833	Maradu	Maradu	Ernakulam	Ernakulam	Kerala	Kerala	9.9365	76.3238	44704
13353531	Marampilly	Marampilly	Ernakulam	Ernakulam	Kerala	Kerala	10.1138	76.4418	23272
10933957	Marancheri	Marancheri	Malappuram	Malappuram	Kerala	Kerala	10.7405	75.9710	35011
11463509	Marattakara	Marattakara	Thrissur District	Thrissur District	Kerala	Kerala	10.4733	76.2558	15817
1263566	Marayur	Marayur	Idukki	Idukki	Kerala	Kerala	10.2764	77.1620	25000
11463857	Marturu	Marturu	Ernakulam	Ernakulam	Kerala	Kerala	10.1717	76.4264	18890
11477730	Marutharod	Marutharod	Palakkad district	Palakkad district	Kerala	Kerala	10.7751	76.6995	24963
1263331	Mattanur	Mattanur	Kannur	Kannur	Kerala	Kerala	11.9302	75.5715	47078
1263285	Mavelikara	Mavelikara	Alappuzha	Alappuzha	Kerala	Kerala	9.2593	76.5564	28300
10910230	Mavitayi	Mavitayi	Kannur	Kannur	Kerala	Kerala	11.8412	75.4770	12286
1263280	Mavoor	Mavoor	Kozhikode	Kozhikode	Kerala	Kerala	11.2667	75.9167	29781
11502105	Mayyanad	Mayyanad	Kollam	Kollam	Kerala	Kerala	8.8373	76.6450	40039
10910263	Mayyil	Mayyil	Kannur	Kannur	Kerala	Kerala	11.9848	75.4384	12490
1263134	Mennanyam	Mennanyam	Kozhikode	Kozhikode	Kerala	Kerala	11.5579	75.7596	15768
11484907	Meppadam	Meppadam	Alappuzha	Alappuzha	Kerala	Kerala	9.3242	76.4934	17067
10925007	Meppayyur	Meppayyur	Kozhikode	Kozhikode	Kerala	Kerala	11.5389	75.7351	13922
11502187	Minad	Minad	Kollam	Kollam	Kerala	Kerala	8.8503	76.6952	29716
11185844	Minalur	Minalur	Thrissur District	Thrissur District	Kerala	Kerala	10.6250	76.2215	6120
10922760	Mokeri	Mokeri	Kannur	Kannur	Kerala	Kerala	11.7776	75.5731	19684
13353584	Moonniyur	Moonniyur	Malappuram	Malappuram	Kerala	Kerala	11.0597	75.9031	55535
11185888	Moothakunnam	Moothakunnam	Ernakulam	Ernakulam	Kerala	Kerala	10.1899	76.2008	27458
13353538	Muhamma	Muhamma	Alappuzha	Alappuzha	Kerala	Kerala	9.6089	76.3608	25861
13353537	Mulamthuruthy	Mulamthuruthy	Ernakulam	Ernakulam	Kerala	Kerala	9.9003	76.3870	25852
11184889	Mulavukad	Mulavukad	Ernakulam	Ernakulam	Kerala	Kerala	10.0136	76.2631	21833
11462971	Mullassheri	Mullassheri	Thrissur District	Thrissur District	Kerala	Kerala	10.5333	76.0858	12165
1262566	Muluppilagadu	Muluppilagadu	Kannur	Kannur	Kerala	Kerala	11.7979	75.4511	23709
11463040	Mundathikod	Mundathikod	Thrissur District	Thrissur District	Kerala	Kerala	10.6446	76.1953	7672
10910255	Munderi	Munderi	Kannur	Kannur	Kerala	Kerala	11.9303	75.4455	21676
1262463	Munnar	मुन्नार	Idukki	Idukki	Kerala	Kerala	10.0882	77.0624	68000
13353521	Muthukulam	Muthukulam	Alappuzha	Alappuzha	Kerala	Kerala	9.2168	76.4592	20740
11462322	Muthutala	Muthutala	Palakkad district	Palakkad district	Kerala	Kerala	10.8354	76.1596	24861
1262338	Muvattupula	Muvattupula	Ernakulam	Ernakulam	Kerala	Kerala	9.9849	76.5773	29664
7279735	Muvattupuzha	मुवात्तुपुझा	Ernakulam	Ernakulam	Kerala	Kerala	9.9799	76.5738	30397
1262302	Nadapuram	Nadapuram	Kozhikode	Kozhikode	Kerala	Kerala	11.6846	75.6549	40230
1262285	Naduvannur	Naduvannur	Kozhikode	Kozhikode	Kerala	Kerala	11.4877	75.7751	25979
11462031	Naduvattam	Naduvattam	Malappuram	Malappuram	Kerala	Kerala	10.8799	76.0020	21273""",
        """11463524	Namminikara	Namminikara	Thrissur District	Thrissur District	Kerala	Kerala	10.4322	76.2542	18067
10929691	Nanminda	Nanminda	Kozhikode	Kozhikode	Kerala	Kerala	11.4232	75.8231	27316
8441929	Nannambra	Nannambra	Malappuram	Malappuram	Kerala	Kerala	10.9921	75.9080	40543
1261864	Narakal	Narakal	Ernakulam	Ernakulam	Kerala	Kerala	10.0383	76.2221	23760
13353487	Narath	Narath	Kannur	Kannur	Kerala	Kerala	11.9602	75.3893	13092
11463378	Natathara	Natathara	Thrissur District	Thrissur District	Kerala	Kerala	10.5092	76.2591	11969
13353564	Nattakam	Nattakam	Kottayam	Kottayam	Kerala	Kerala	9.5453	76.5141	38599
1261553	Nedumangad	Nedumangad	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.6027	77.0014	60161
8618019	Nedumbassery	Nedumbassery	Ernakulam	Ernakulam	Kerala	Kerala	10.1565	76.4017	29706
11184656	Nedumpana	Nedumpana	Kollam	Kollam	Kerala	Kerala	8.9080	76.6930	29454
11463495	Nedumpura	Nedumpura	Thrissur District	Thrissur District	Kerala	Kerala	10.7328	76.2644	12399
13353559	Neduva	Neduva	Malappuram	Malappuram	Kerala	Kerala	11.0567	75.8668	35996
11463056	Nelluvayi	Nelluvayi	Thrissur District	Thrissur District	Kerala	Kerala	10.6807	76.1820	5994
1261470	Neyyattinkara	Neyyattinkara	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.3985	77.0859	88104
1261398	Nilambur	Nilambur	Malappuram	Malappuram	Kerala	Kerala	11.2727	76.2257	46366
1261394	Nileshwar	Nileshwar	Kasaragod District	Kasaragod District	Kerala	Kerala	12.2595	75.1352	25405
10929452	Nocchad	Nocchad	Kozhikode	Kozhikode	Kerala	Kerala	11.5273	75.7549	26857
11501674	Ochira	Ochira	Kollam	Kollam	Kerala	Kerala	9.1348	76.5117	28412
13353577	Olavanna	Olavanna	Kozhikode	Kozhikode	Kerala	Kerala	11.2184	75.8325	43895
13353506	Ongallur-I	Ongallur-I	Palakkad district	Palakkad district	Kerala	Kerala	10.8027	76.2185	16998
13353540	Ongallur-II	Ongallur-II	Palakkad district	Palakkad district	Kerala	Kerala	10.7897	76.2190	26273
11462955	Orumanayur	Orumanayur	Thrissur District	Thrissur District	Kerala	Kerala	10.5701	76.0291	14064
13353565	Othukkungal	Othukkungal	Malappuram	Malappuram	Kerala	Kerala	11.0283	76.0290	39139
1261008	Ottapalam	ओट्टापालम	Palakkad district	Palakkad district	Kerala	Kerala	10.7735	76.3776	53792
13353481	Padiyam	Padiyam	Thrissur District	Thrissur District	Kerala	Kerala	10.4526	76.1030	11623
13353525	Paippad	Paippad	Kottayam	Kottayam	Kerala	Kerala	9.4246	76.5848	21338
13353527	Palai	Palai	Kottayam	Kottayam	Kerala	Kerala	9.7131	76.6833	22056
1260728	Palakkad	पलक्कड	Palakkad district	Palakkad district	Kerala	Kerala	10.7732	76.6537	132728
13353510	Palayad	Palayad	Kozhikode	Kozhikode	Kerala	Kerala	11.5505	75.6289	18141
13353583	Pallichal	Pallichal	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.4498	77.0257	53861
13353579	Pallikal	Pallikal	Malappuram	Malappuram	Kerala	Kerala	11.1372	75.9257	46962
10877851	Pallikere	Pallikere	Kasaragod District	Kasaragod District	Kerala	Kerala	12.4060	75.0397	14334
10910174	Pallikunnu	Pallikunnu	Kannur	Kannur	Kerala	Kerala	11.8899	75.3565	27820
12639820	Pallipuram	Pallipuram	Alappuzha	Alappuzha	Kerala	Kerala	9.7550	76.3572	28276
11205260	Paluvai	Paluvai	Thrissur District	Thrissur District	Kerala	Kerala	10.5783	76.0554	9127
13353576	Panachikkad	Panachikkad	Kottayam	Kottayam	Kerala	Kerala	9.5297	76.5406	43595
1260606	Panamaram	Panamaram	Wayanad	Wayanad	Kerala	Kerala	11.7401	76.0737	11651
13353494	Panangad	Panangad	Thrissur District	Thrissur District	Kerala	Kerala	10.2728	76.1748	15630
11502044	Panayattur Vadakkumbhagam	Panayattur Vadakkumbhagam	Kollam	Kollam	Kerala	Kerala	8.9546	76.6185	25607
10924946	Panniyannur	Panniyannur	Kannur	Kannur	Kerala	Kerala	11.7486	75.5756	22308
6619512	Panoor	Panoor	Kannur	Kannur	Kerala	Kerala	11.7594	75.5784	17438
13353534	Pantheeramkavu	Pantheeramkavu	Kozhikode	Kozhikode	Kerala	Kerala	11.2305	75.8518	24537
1260406	Pappinissheri	Pappinissheri	Kannur	Kannur	Kerala	Kerala	11.9566	75.3403	35134
13353499	Pappinivattom	Pappinivattom	Thrissur District	Thrissur District	Kerala	Kerala	10.2937	76.1583	15336
11462980	Parakad	Parakad	Thrissur District	Thrissur District	Kerala	Kerala	10.5005	76.1540	9093
13353472	Paralam	Paralam	Thrissur District	Thrissur District	Kerala	Kerala	10.4591	76.1942	9187
11184591	Parappukkara	Parappukkara	Thrissur District	Thrissur District	Kerala	Kerala	10.4005	76.2493	11893
13353561	Parappur	Parappur	Malappuram	Malappuram	Kerala	Kerala	11.0121	75.9947	36270
1260354	Paravur Tekkumbhagam	Paravur Tekkumbhagam	Kollam	Kollam	Kerala	Kerala	8.7947	76.6680	38946
1260304	Pariyapuram	Pariyapuram	Malappuram	Malappuram	Kerala	Kerala	11.0167	75.8667	22766
10892271	Pariyaram	Pariyaram	Kannur	Kannur	Kerala	Kerala	12.0588	75.3248	20405
1260225	Parur	Parur	Ernakulam	Ernakulam	Kerala	Kerala	10.1477	76.2300	31503
1260138	Pathanamthitta	Pathanamthitta	Pattanamtitta	Pattanamtitta	Kerala	Kerala	9.2667	76.7833	38285
13353543	Pathirappally	Pathirappally	Alappuzha	Alappuzha	Kerala	Kerala	9.5354	76.3221	27445
10922736	Patiriyat	Patiriyat	Kannur	Kannur	Kerala	Kerala	11.8490	75.5147	18008
1260052	Pattambi	Pattambi	Palakkad district	Palakkad district	Kerala	Kerala	10.8001	76.1841	28632
1260041	Pattiyurgramam	Pattiyurgramam	Alappuzha	Alappuzha	Kerala	Kerala	9.1774	76.5011	23460
10922743	Pattyam	Pattyam	Kannur	Kannur	Kerala	Kerala	11.7930	75.5641	20161
10922733	Patuvilayi	Patuvilayi	Kannur	Kannur	Kerala	Kerala	11.8656	75.5233	20598
11462957	Pavaratti	Pavaratti	Thrissur District	Thrissur District	Kerala	Kerala	10.5648	76.0625	12299
1259994	Payyanur	Payyanur	Kannur	Kannur	Kerala	Kerala	12.0935	75.2025	72111
11462885	Pazhanji	Pazhanji	Thrissur District	Thrissur District	Kerala	Kerala	10.6882	76.0531	14067
11462943	Peragam	Peragam	Thrissur District	Thrissur District	Kerala	Kerala	10.5989	76.0240	12072
13353505	Peralassery	Peralassery	Kannur	Kannur	Kerala	Kerala	11.8322	75.4825	16821
11184579	Peramangalam	Peramangalam	Thrissur District	Thrissur District	Kerala	Kerala	10.5733	76.1689	13260
11463041	Peringandur	Peringandur	Thrissur District	Thrissur District	Kerala	Kerala	10.6246	76.1988	5577
13353567	Peringathur	Peringathur	Kannur	Kannur	Kerala	Kerala	11.7137	75.5860	40292
11452719	Peringottupulam	Peringottupulam	Malappuram	Malappuram	Kerala	Kerala	11.0268	76.0987	36602
13353522	Perinjanam	Perinjanam	Thrissur District	Thrissur District	Kerala	Kerala	10.3133	76.1485	21012
1259881	Perintalmanna	पेरिंतलमन्ना	Malappuram	Malappuram	Kerala	Kerala	10.9772	76.2254	49723
10878016	Perole	Perole	Kasaragod District	Kasaragod District	Kerala	Kerala	12.2573	75.1393	14965
10929726	Perumanna	Perumanna	Kozhikode	Kozhikode	Kerala	Kerala	11.2529	75.8906	35460
13353573	Perumbaikad	Perumbaikad	Kottayam	Kottayam	Kerala	Kerala	9.6183	76.5313	42839
7279739	Perumbavoor	Perumbavoor	Ernakulam	Ernakulam	Kerala	Kerala	10.1069	76.4737	28110
1259857	Perumpavur	Perumpavur	Ernakulam	Ernakulam	Kerala	Kerala	10.1154	76.4761	27105
11502057	Perunad	Perunad	Kollam	Kollam	Kerala	Kerala	8.9490	76.6427	35173
11184575	Peruvallur	Peruvallur	Malappuram	Malappuram	Kerala	Kerala	11.1048	75.9327	34941
1259880	Perya	Perya	Wayanad	Wayanad	Kerala	Kerala	11.8333	75.8541	12659
10910220	Pinarayi	Pinarayi	Kannur	Kannur	Kerala	Kerala	11.8049	75.4810	16801
1259541	Piravam	Piravam	Ernakulam	Ernakulam	Kerala	Kerala	9.8667	76.5000	28254
11477647	Pirayiri	Pirayiri	Palakkad district	Palakkad district	Kerala	Kerala	10.7652	76.6318	41359
1260456	Ponmana	Ponmana	Kollam	Kollam	Kerala	Kerala	9.0080	76.5202	29139
10930086	Ponmundam	Ponmundam	Malappuram	Malappuram	Kerala	Kerala	10.9536	75.9468	25855
1259411	Ponnani	Ponnani	Malappuram	Malappuram	Kerala	Kerala	10.7669	75.9252	105512
13353479	Poomangalam	Poomangalam	Thrissur District	Thrissur District	Kerala	Kerala	10.3113	76.1929	11141
13353504	Porathissery	Porathissery	Thrissur District	Thrissur District	Kerala	Kerala	10.3764	76.2015	16768
11462887	Porkolam	Porkolam	Thrissur District	Thrissur District	Kerala	Kerala	10.6768	76.0694	6503
11463017	Pottor	Pottor	Thrissur District	Thrissur District	Kerala	Kerala	10.5791	76.2026	7848
11463928	Poyya	Poyya	Thrissur District	Thrissur District	Kerala	Kerala	10.2099	76.2551	10478
1259296	Pudunagaram	Pudunagaram	Palakkad district	Palakkad district	Kerala	Kerala	10.6802	76.6836	17892
11500480	Pudusseri	Pudusseri	Palakkad district	Palakkad district	Kerala	Kerala	10.7582	76.7859	16629
13353517	Pudussery West	Pudussery West	Palakkad district	Palakkad district	Kerala	Kerala	10.7880	76.7279	20140
11462917	Pukkod	Pukkod	Thrissur District	Thrissur District	Kerala	Kerala	10.6236	76.0426	9366
10929812	Pulakkod	Pulakkod	Kozhikode	Kozhikode	Kerala	Kerala	11.3097	75.9500	29872
13353483	Pullur	Pullur	Thrissur District	Thrissur District	Kerala	Kerala	10.3450	76.2445	12656
1259243	Punalur	Punalur	Kollam	Kollam	Kerala	Kerala	9.0196	76.9226	47263
10933954	Punnayur	Punnayur	Thrissur District	Thrissur District	Kerala	Kerala	10.6521	75.9951	19387
11184492	Puranattukara	Puranattukara	Thrissur District	Thrissur District	Kerala	Kerala	10.5453	76.1522	10655
11184488	Puthencruz	Puthencruz	Ernakulam	Ernakulam	Kerala	Kerala	9.9773	76.4105	22378
11463136	Puthenvelikara	Puthenvelikara	Ernakulam	Ernakulam	Kerala	Kerala	10.1851	76.2454	33372
11184558	Puthukkad	Puthukkad	Thrissur District	Thrissur District	Kerala	Kerala	10.4177	76.2701	12615
13353519	Puthuppally	Puthuppally	Kottayam	Kottayam	Kerala	Kerala	9.5575	76.5748	29635
11477665	Puthuppariyaram	Puthuppariyaram	Palakkad district	Palakkad district	Kerala	Kerala	10.8131	76.6287	30895
11463506	Puthur	Puthur	Thrissur District	Thrissur District	Kerala	Kerala	10.4874	76.2793	17430
11502193	Puttankulam	Puttankulam	Kollam	Kollam	Kerala	Kerala	8.8138	76.7179	29447
10929728	Puvatuparamba	Puvatuparamba	Kozhikode	Kozhikode	Kerala	Kerala	11.2710	75.8894	27598
11462998	Puzhakkal	Puzhakkal	Thrissur District	Thrissur District	Kerala	Kerala	10.5471	76.1777	8609
10910185	Puzhathi	Puzhathi	Kannur	Kannur	Kerala	Kerala	11.9011	75.3892	35212
1258747	Ramamangalam	Ramamangalam	Ernakulam	Ernakulam	Kerala	Kerala	9.9333	76.5000	9999
10858989	Ramanattukara	Ramanattukara	Kozhikode	Kozhikode	Kerala	Kerala	11.1780	75.8689	35937
1256558	Shertallai	Shertallai	Alappuzha	Alappuzha	Kerala	Kerala	9.6858	76.3400	45474
1256432	Shoranur	Shoranur	Palakkad district	Palakkad district	Kerala	Kerala	10.7618	76.2708	43533
13353533	Sreekaryam	Sreekaryam	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.5488	76.9172	23528
11500836	Srikandamangalam	Srikandamangalam	Alappuzha	Alappuzha	Kerala	Kerala	9.6594	76.3633	23681
1255172	Talakkad	Talakkad	Malappuram	Malappuram	Kerala	Kerala	10.8846	75.9309	35820
10929642	Talakkolattur	Talakkolattur	Kozhikode	Kozhikode	Kerala	Kerala	11.3537	75.7580	29388
11502184	Talattala	Talattala	Kollam	Kollam	Kerala	Kerala	8.8738	76.6716	37517
13353536	Talikkulam	Talikkulam	Thrissur District	Thrissur District	Kerala	Kerala	10.4404	76.0948	25507
1255121	Taliparamba	Taliparamba	Kannur	Kannur	Kerala	Kerala	12.0416	75.3593	72465
10930101	Tanalur	Tanalur	Malappuram	Malappuram	Kerala	Kerala	10.9515	75.9096	47976
11462936	Tayikkad	Tayikkad	Thrissur District	Thrissur District	Kerala	Kerala	10.5916	76.0611	6594
11463872	Tekkumbagam	Tekkumbagam	Ernakulam	Ernakulam	Kerala	Kerala	10.1234	76.4166	10798
1254780	Tellicherry	तालासेरी	Kannur	Kannur	Kerala	Kerala	11.7481	75.4929	97201
10929901	Tennala	Tennala	Malappuram	Malappuram	Kerala	Kerala	10.9934	75.9350	56546
12625364	Thaikkattussery	Thaikkattussery	Alappuzha	Alappuzha	Kerala	Kerala	9.7715	76.3439	20874
7303235	Thanneermukkom	Thanneermukkom	Alappuzha	Alappuzha	Kerala	Kerala	9.6634	76.3807	31525
1254645	Thanniyam	Thanniyam	Thrissur District	Thrissur District	Kerala	Kerala	10.4167	76.1333	9743
11184375	Thazhakara	Thazhakara	Alappuzha	Alappuzha	Kerala	Kerala	9.2502	76.5674	14596
13353535	Thazhecode	Thazhecode	Kozhikode	Kozhikode	Kerala	Kerala	11.3226	75.9758	25116
13353498	Thekkumkara	Thekkumkara	Thrissur District	Thrissur District	Kerala	Kerala	10.2819	76.2132	15258
13353553	Thenhippalam	Thenhippalam	Malappuram	Malappuram	Kerala	Kerala	11.1323	75.8822	32045
13353484	Thirumittacode-II	Thirumittacode-II	Palakkad district	Palakkad district	Kerala	Kerala	10.7317	76.1607	12855
11002689	Thirunavaya	Thirunavaya	Malappuram	Malappuram	Kerala	Kerala	10.8746	75.9855	24790
1254163	Thiruvananthapuram	तिरुअनन्तपुरम्	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.4855	76.9492	788271
13353530	Thiruvankulam	Thiruvankulam	Ernakulam	Ernakulam	Kerala	Kerala	9.9468	76.3666	23160
13353539	Thodiyoor	Thodiyoor	Kollam	Kollam	Kerala	Kerala	9.0780	76.5777	25884
9072827	Thodupuzha	तोडुपुज़ा	Idukki	Idukki	Kerala	Kerala	9.8939	76.7222	52045
13353468	Tholur	Tholur	Thrissur District	Thrissur District	Kerala	Kerala	10.5718	76.1291	7454
7660032	Thottada	Thottada	Kannur	Kannur	Kerala	Kerala	11.8385	75.4208	40818
1254187	Thrissur	Thrissur	Thrissur District	Thrissur District	Kerala	Kerala	10.5167	76.2167	315957
13353492	Thurayur	Thurayur	Kozhikode	Kozhikode	Kerala	Kerala	11.5280	75.6709	14176
1254522	Tikkotti	Tikkotti	Kerala	Kerala	Kerala	Kerala	11.4833	75.6167	27051
11502076	Tirkadavur	Tirkadavur	Kollam	Kollam	Kerala	Kerala	8.9240	76.5910	39285
1254346	Tirur	Tirur	Malappuram	Malappuram	Kerala	Kerala	10.9137	75.9212	56058
1254345	Tirurangadi	Tirurangadi	Malappuram	Malappuram	Kerala	Kerala	11.0432	75.9234	56632
1254335	Tiruvalla	Tiruvalla	Pattanamtitta	Pattanamtitta	Kerala	Kerala	9.3816	76.5749	57223
11502168	Trikonavattam	Trikonavattam	Kollam	Kollam	Kerala	Kerala	8.8899	76.6659	41609
11463513	Trikur	Trikur	Thrissur District	Thrissur District	Kerala	Kerala	10.4614	76.2734	13093
10930089	Triprangod	Triprangod	Malappuram	Malappuram	Kerala	Kerala	10.8422	75.9486	41167
1254170	Tripunittura	Tripunittura	Ernakulam	Ernakulam	Kerala	Kerala	9.9428	76.3333	69390""",
        """1254165	Trittala	Trittala	Palakkad district	Palakkad district	Kerala	Kerala	10.8030	76.1288	27796
10924934	Tuneri	Tuneri	Kozhikode	Kozhikode	Kerala	Kerala	11.6970	75.6349	23421
10877842	Uduma	Uduma	Kasaragod District	Kasaragod District	Kerala	Kerala	12.4359	75.0181	8115
13353546	Uliyazhathura	Uliyazhathura	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.5816	76.9224	28230
10929613	Ulliyeri	Ulliyeri	Kozhikode	Kozhikode	Kerala	Kerala	11.4525	75.7666	32509
1253730	Uppala	Uppala	Kasaragod District	Kasaragod District	Kerala	Kerala	12.6844	74.9007	11542
1253705	Urakam	Urakam	Thrissur District	Thrissur District	Kerala	Kerala	10.4333	76.2167	13149
13353547	Urakam	Urakam	Malappuram	Malappuram	Kerala	Kerala	11.0512	75.9883	29157
11463126	Vadakakarai	Vadakakarai	Ernakulam	Ernakulam	Kerala	Kerala	10.1664	76.2018	20571
1253606	Vadakancheri	Vadakancheri	Thrissur District	Thrissur District	Kerala	Kerala	10.6604	76.2466	15674
11462894	Vadakkekkad	Vadakkekkad	Thrissur District	Thrissur District	Kerala	Kerala	10.6635	76.0033	15811
11463869	Vadakkumbagam	Vadakkumbagam	Ernakulam	Ernakulam	Kerala	Kerala	10.1418	76.4168	11727
13353475	Vadakkumkara	Vadakkumkara	Thrissur District	Thrissur District	Kerala	Kerala	10.3042	76.2189	10407
13353550	Vadanappally	Vadanappally	Thrissur District	Thrissur District	Kerala	Kerala	10.4690	76.0813	30657
11463555	Vadapadam	Vadapadam	Thrissur District	Thrissur District	Kerala	Kerala	10.2673	76.2666	11573
1253544	Vaikam	Vaikam	Kottayam	Kottayam	Kerala	Kerala	9.7486	76.3964	23234
11487287	Vakkam	Vakkam	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.6845	76.7675	19267
10910199	Valavilcheleri	Valavilcheleri	Kannur	Kannur	Kerala	Kerala	11.9525	75.4043	10848
10924957	Valayam	Valayam	Kozhikode	Kozhikode	Kerala	Kerala	11.7256	75.6492	14328
13353485	Vallachira	Vallachira	Thrissur District	Thrissur District	Kerala	Kerala	10.4384	76.2271	12970
8443029	Vaniyamkulam	Vaniyamkulam	Palakkad district	Palakkad district	Kerala	Kerala	10.7830	76.3336	16085
11462961	Vanmenad	Vanmenad	Thrissur District	Thrissur District	Kerala	Kerala	10.5567	76.0624	8377
13353507	Varam	Varam	Kannur	Kannur	Kerala	Kerala	11.8996	75.4132	17008
13353541	Varappuzha	Varappuzha	Ernakulam	Ernakulam	Kerala	Kerala	10.0759	76.2715	26750
1253392	Varkala	वर्कला	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.7333	76.7167	43276
8442946	Vatakemuri	Vatakemuri	Thrissur District	Thrissur District	Kerala	Kerala	10.4176	76.1542	9585
11487540	Vattiyurkavu	Vattiyurkavu	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.5247	76.9889	47187
1253340	Vayalar	Vayalar	Alappuzha	Alappuzha	Kerala	Kerala	9.7116	76.3389	25094
11462910	Vayilathur	Vayilathur	Thrissur District	Thrissur District	Kerala	Kerala	10.6392	76.0157	10298
13353582	Vazhakkala	Vazhakkala	Ernakulam	Ernakulam	Kerala	Kerala	10.0124	76.3263	51242
11463882	Vazhakulam	Vazhakulam	Ernakulam	Ernakulam	Kerala	Kerala	10.0938	76.4198	18358
13353562	Vazhayur	Vazhayur	Malappuram	Malappuram	Kerala	Kerala	11.2173	75.8999	36909
11463359	Vellanikkara	Vellanikkara	Thrissur District	Thrissur District	Kerala	Kerala	10.5475	76.2583	6167
13353471	Vellookkara	Vellookkara	Thrissur District	Thrissur District	Kerala	Kerala	10.3232	76.2160	8146
13353480	Velloorkunnam	Velloorkunnam	Ernakulam	Ernakulam	Kerala	Kerala	10.0047	76.5474	11576
11487382	Vellur	Vellur	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.6262	76.8305	22816
11462993	Veluthur	Veluthur	Thrissur District	Thrissur District	Kerala	Kerala	10.5397	76.2237	11602
13353558	Venganoor	Venganoor	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.3964	77.0033	35963
13353581	Vengara	Vengara	Malappuram	Malappuram	Kerala	Kerala	11.0508	75.9781	48600
13353465	Venginissery	Venginissery	Thrissur District	Thrissur District	Kerala	Kerala	10.4681	76.2006	5533
11463913	Vengola Kizhakkumbagam	Vengola Kizhakkumbagam	Ernakulam	Ernakulam	Kerala	Kerala	10.0637	76.4761	32697
11462978	Venkidanga	Venkidanga	Thrissur District	Thrissur District	Kerala	Kerala	10.5192	76.0860	11335
11487471	Vettanad	Vettanad	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.6059	76.9424	27140
1253216	Vettur	Vettur	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.7174	76.7258	37219
13353548	Vijayapuram	Vijayapuram	Kottayam	Kottayam	Kerala	Kerala	9.5912	76.5612	29248
13353560	Vilappil	Vilappil	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.5222	77.0400	36212
13353552	Vilavoorkkal	Vilavoorkkal	Thiruvananthapuram	Thiruvananthapuram	Kerala	Kerala	8.4809	77.0220	31761
13353556	Villiappally	Villiappally	Kozhikode	Kozhikode	Kerala	Kerala	11.6250	75.6287	34502
1253073	Vypin	Vypin	Ernakulam	Ernakulam	Kerala	Kerala	9.9667	76.2500	23717
9782154	Choglamsar	Choglamsar	Leh	Leh	Ladakh	Ladakh	34.1116	77.5879	10754
1267776	Kargil	करगिल	Kargil	Kargil	Ladakh	Ladakh	34.5577	76.1262	16338
1264976	Leh	लेह	Leh	Leh	Ladakh	Ladakh	34.1650	77.5840	37475
1260942	Padam	Padam	Kargil	Kargil	Ladakh	Ladakh	33.4666	76.8849	25000
12382221	Agatti	Agatti	Lakshadweep	Lakshadweep	Lakshadweep	Lakshadweep	10.8352	72.1822	7700
12382220	Amini	Amini	Lakshadweep	Lakshadweep	Lakshadweep	Lakshadweep	11.1141	72.7191	7843
12382219	Andrott	Andrott	Lakshadweep	Lakshadweep	Lakshadweep	Lakshadweep	10.8119	73.6741	11191
12382222	Kadmat	Kadmat	Lakshadweep	Lakshadweep	Lakshadweep	Lakshadweep	11.2247	72.7748	5404
1267390	Kavaratti	कवरत्ती	Lakshadweep	Lakshadweep	Lakshadweep	Lakshadweep	10.5669	72.6420	11210
11185845	Minicoy	Minicoy	Lakshadweep	Lakshadweep	Lakshadweep	Lakshadweep	8.2890	73.0617	10447
1279299	Agar	Agar	Agar Malwa	Agar Malwa	Madhya Pradesh	मध्य प्रदेश	23.7118	76.0157	37917
10689564	Ahirkheri	Ahirkheri	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.6800	75.8048	10165
1279181	Ajaigarh	Ajaigarh	Panna	Panna	Madhya Pradesh	मध्य प्रदेश	24.8988	80.2592	16656
13353611	Akoda	Akoda	Bhind	Bhind	Madhya Pradesh	मध्य प्रदेश	26.5334	78.9036	12534
1279110	Akodia	अकोडिया	Shajapur	Shajapur	Madhya Pradesh	मध्य प्रदेश	23.3803	76.5987	11652
1279072	Alampur	Alampur	Bhind	Bhind	Madhya Pradesh	मध्य प्रदेश	26.0251	78.7970	10686
1258815	Alirajpur	अलिराजपुर	Alirajpur	Alirajpur	Madhya Pradesh	मध्य प्रदेश	22.3039	74.3557	28498
1278964	Alot	अलोट	Ratlam	Ratlam	Madhya Pradesh	मध्य प्रदेश	23.7634	75.5566	24115
1278923	Amanganj	Amanganj	Panna	Panna	Madhya Pradesh	मध्य प्रदेश	24.4266	80.0358	13886
1278905	Amarkantak	अमरकंटक	Anuppur	Anuppur	Madhya Pradesh	मध्य प्रदेश	22.6749	81.7591	8416
1278899	Amarpatan	Amarpatan	Satna	Satna	Madhya Pradesh	मध्य प्रदेश	24.3137	80.9770	19409
1278889	Amarwara	Amarwara	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.2978	79.1694	14141
1278868	Ambah	Ambah	Morena	Morena	Madhya Pradesh	मध्य प्रदेश	26.7042	78.2268	47177
10210430	Ambara	Ambara	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.1902	78.6708	6282
10458113	Amkhera	Amkhera	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.2133	79.9334	8957
1278775	Amla	Amla	Betul	Betul	Madhya Pradesh	मध्य प्रदेश	21.9248	78.1279	30215
13353615	Amlai	Amlai	Shahdol	Shahdol	Madhya Pradesh	मध्य प्रदेश	23.1984	81.5806	30354
1278588	Anjad	Anjad	Barwani	Barwani	Madhya Pradesh	मध्य प्रदेश	22.0417	75.0552	26289
1278516	Antri	Antri	Gwalior	Gwalior	Madhya Pradesh	मध्य प्रदेश	26.0580	78.2103	9949
1278508	Anuppur	Anuppur	Anuppur	Anuppur	Madhya Pradesh	मध्य प्रदेश	23.1034	81.6908	19899
1278365	Aron	Aron	Guna	Guna	Madhya Pradesh	मध्य प्रदेश	24.3811	77.4174	28010
1278297	Ashoknagar	अशोकनगर	Ashoknagar	Ashoknagar	Madhya Pradesh	मध्य प्रदेश	24.5758	77.7312	81828
1278294	Ashta	Ashta	Sehore	Sehore	Madhya Pradesh	मध्य प्रदेश	23.0175	76.7221	53184
1278196	Athner	अठनेर	Betul	Betul	Madhya Pradesh	मध्य प्रदेश	21.6238	77.9152	11915
1278073	Babai	Babai	Narmadapuram district	Narmadapuram district	Madhya Pradesh	मध्य प्रदेश	22.7026	77.9349	16741
8740328	Bada Malhera	Bada Malhera	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	24.5641	79.3071	18335
1278006	Badarwas	Badarwas	Shivpuri	Shivpuri	Madhya Pradesh	मध्य प्रदेश	24.9752	77.5649	13571
8740814	Badi	Badi	Raisen	Raisen	Madhya Pradesh	मध्य प्रदेश	23.0367	78.0842	19603
1277970	Badnawar	Badnawar	Dhar	Dhar	Madhya Pradesh	मध्य प्रदेश	23.0218	75.2327	20917
1277905	Bag	Bag	Dhar	Dhar	Madhya Pradesh	मध्य प्रदेश	22.3590	74.7905	9274
1277874	Bagli	Bagli	Dewas	Dewas	Madhya Pradesh	मध्य प्रदेश	22.6412	76.3488	10764
1277776	Baihar	बैहर	Balaghat	Balaghat	Madhya Pradesh	मध्य प्रदेश	22.1013	80.5497	16650
1277770	Baikunthpur	बैकुंठपुर	Rewa	Rewa	Madhya Pradesh	मध्य प्रदेश	24.7277	81.4098	10282
1277661	Balaghat	Balaghat	Balaghat	Balaghat	Madhya Pradesh	मध्य प्रदेश	21.8156	80.1885	84261
1277613	Baldeogarh	बलदेवगढ	Tikamgarh	Tikamgarh	Madhya Pradesh	मध्य प्रदेश	24.7562	79.0671	9079
1277482	Bamaur	Bamaur	Morena	Morena	Madhya Pradesh	मध्य प्रदेश	26.3390	78.1010	32838
1277470	Bamhni	Bamhni	Mandla	Mandla	Madhya Pradesh	मध्य प्रदेश	22.4822	80.3716	10266
1277455	Bamna	Bamna	Jhabua	Jhabua	Madhya Pradesh	मध्य प्रदेश	23.0945	74.7616	9034
1277442	Bamor Kalan	Bamor Kalan	Shivpuri	Shivpuri	Madhya Pradesh	मध्य प्रदेश	24.8930	78.1510	27860
1277450	Bamora	Bamora	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	24.0554	78.0893	8493
1277398	Banda	Banda	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	24.0449	78.9609	30923
10689453	Bangarda	Bangarda	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.7592	75.7954	15761
10689545	Bangarda Chhota	Bangarda Chhota	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.7435	75.8145	64213
13353613	Bangawan	Bangawan	Anuppur	Anuppur	Madhya Pradesh	मध्य प्रदेश	23.1926	82.1272	20873
10689554	Bank	Bank	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.7030	75.8039	18534
10456479	Bansatarkheda	Bansatarkheda	Damoh	Damoh	Madhya Pradesh	मध्य प्रदेश	23.7919	79.3390	5458
7005112	Baragaon	Baragaon	Tikamgarh	Tikamgarh	Madhya Pradesh	मध्य प्रदेश	24.5682	79.0185	9282
1277055	Barauda	Barauda	Ratlam	Ratlam	Madhya Pradesh	मध्य प्रदेश	23.5575	75.2489	8700
1277046	Barauni	Barauni	Datia	Datia	Madhya Pradesh	मध्य प्रदेश	25.6851	78.3754	10309
1277008	Barela	बरेल	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.0968	80.0508	12620
1277005	Bareli	बरेली	Raisen	Raisen	Madhya Pradesh	मध्य प्रदेश	23.0044	78.2301	34663
1276983	Barghat	Barghat	Seoni	Seoni	Madhya Pradesh	मध्य प्रदेश	22.0307	79.7328	12100
1276982	Bargi	Bargi	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	22.9914	79.8755	17588
1276956	Barhi	Barhi	Katni	Katni	Madhya Pradesh	मध्य प्रदेश	23.9033	80.8152	13946
10520256	Barigarh	Barigarh	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	25.2325	80.0347	8918
1276916	Barkuhi	Barkuhi	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.1901	78.7047	9895
1275209	Barmhan Kalan	Barmhan Kalan	Narsimhapur	Narsimhapur	Madhya Pradesh	मध्य प्रदेश	23.0346	79.0209	8143
1276897	Barnagar	Barnagar	Ujjain	Ujjain	Madhya Pradesh	मध्य प्रदेश	23.0489	75.3780	36438
1276890	Barod	Barod	Agar Malwa	Agar Malwa	Madhya Pradesh	मध्य प्रदेश	23.7889	75.8116	13834
1276885	Baroda	Baroda	Sheopur	Sheopur	Madhya Pradesh	मध्य प्रदेश	25.5000	76.6500	18437
1276817	Barwah	Barwah	Khargone	Khargone	Madhya Pradesh	मध्य प्रदेश	22.2539	76.0385	26459
1276810	Barwani	Barwani	Barwani	Barwani	Madhya Pradesh	मध्य प्रदेश	22.0323	74.8998	55504
1276752	Basoda	Basoda	Vidisha	Vidisha	Madhya Pradesh	मध्य प्रदेश	23.8515	77.9365	78289
1276621	Begamganj	Begamganj	Raisen	Raisen	Madhya Pradesh	मध्य प्रदेश	23.5992	78.3406	34031
1276455	Beohari	Beohari	Shahdol	Shahdol	Madhya Pradesh	मध्य प्रदेश	24.0242	81.3783	24545
1276449	Berasia	बेरासिया	Bhopal	Bhopal	Madhya Pradesh	मध्य प्रदेश	23.6313	77.4335	30951
1276400	Betma	Betma	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.6865	75.6146	15999
1276389	Betul	Betul	Betul	Betul	Madhya Pradesh	मध्य प्रदेश	21.9006	77.9023	103330
1276388	Betul Bazar	Betul Bazar	Betul	Betul	Madhya Pradesh	मध्य प्रदेश	21.8557	77.9291	10630
1276374	Bhabhra	Bhabhra	Alirajpur	Alirajpur	Madhya Pradesh	मध्य प्रदेश	22.5305	74.3285	10968
10531442	Bhainsa	Bhainsa	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	23.8648	78.7300	5144
1276265	Bhainsdehi	भैंसदेही	Betul	Betul	Madhya Pradesh	मध्य प्रदेश	21.6449	77.6302	16400
1276178	Bhander	Bhander	Datia	Datia	Madhya Pradesh	मध्य प्रदेश	25.7358	78.7455	25204
1276152	Bhanpura	Bhanpura	Mandsaur	Mandsaur	Madhya Pradesh	मध्य प्रदेश	24.5130	75.7469	21013
1276093	Bharweli	Bharweli	Balaghat	Balaghat	Madhya Pradesh	मध्य प्रदेश	21.8373	80.2271	10357
1276027	Bhawani Mandi	Bhawani Mandi	Mandsaur	Mandsaur	Madhya Pradesh	मध्य प्रदेश	24.4158	75.8355	42283
1275996	Bheraghat	Bheraghat	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.1317	79.8011	6657
1275978	Bhikangaon	Bhikangaon	Khargone	Khargone	Madhya Pradesh	मध्य प्रदेश	21.8676	75.9639	16217
13353608	Bhilakhedi	Bhilakhedi	Narmadapuram district	Narmadapuram district	Madhya Pradesh	मध्य प्रदेश	22.5992	77.7035	9540
1275926	Bhind	भिंड	Bhind	Bhind	Madhya Pradesh	मध्य प्रदेश	26.5667	78.7873	197585
1275905	Bhitarwar	Bhitarwar	Gwalior	Gwalior	Madhya Pradesh	मध्य प्रदेश	25.7922	78.1108	19096
1275845	Bhonrasa	Bhonrasa	Dewas	Dewas	Madhya Pradesh	मध्य प्रदेश	22.9930	76.2098	12166
1275841	Bhopal	भोपाल	Bhopal	Bhopal	Madhya Pradesh	मध्य प्रदेश	23.2547	77.4029	1798218
1275762	Biaora	Biaora	Rajgarh	Rajgarh	Madhya Pradesh	मध्य प्रदेश	23.9205	76.9107	49093
1275753	Bichhia	Bichhia	Mandla	Mandla	Madhya Pradesh	मध्य प्रदेश	22.4505	80.7024	10427
10689674	Bicholi Hapsi	Bicholi Hapsi	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.7155	75.9394	8774
1275705	Bijaipur	Bijaipur	Sheopur	Sheopur	Madhya Pradesh	मध्य प्रदेश	26.0505	77.3714	16964
1275694	Bijawar	Bijawar	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	24.6235	79.4899	20513
1275688	Bijeraghogarh	Bijeraghogarh	Katni	Katni	Madhya Pradesh	मध्य प्रदेश	23.9955	80.6066	8371
1275674	Bijrauni	Bijrauni	Shivpuri	Shivpuri	Madhya Pradesh	मध्य प्रदेश	24.9330	77.6435	5743
13353616	Bijuri	Bijuri	Anuppur	Anuppur	Madhya Pradesh	मध्य प्रदेश	23.2524	82.1167	32682""",
        """1275629	Bilaua	Bilaua	Gwalior	Gwalior	Madhya Pradesh	मध्य प्रदेश	26.0501	78.2752	12893
10458124	Bilpura	Bilpura	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.2216	79.9917	14349
6990539	Bina	Bina	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	24.1716	78.1876	64529
9171965	Birsinghpur	Birsinghpur	Satna	Satna	Madhya Pradesh	मध्य प्रदेश	24.7980	80.9729	14339
1275384	Bodri	बोद्री	Shahdol	Shahdol	Madhya Pradesh	मध्य प्रदेश	23.1652	81.4326	14491
1275314	Bora	Bora	Rajgarh	Rajgarh	Madhya Pradesh	मध्य प्रदेश	23.6585	76.8112	9886
10214095	Borgaon	Borgaon	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	21.5611	78.8131	7497
8740799	Budhni	Budhni	Sehore	Sehore	Madhya Pradesh	मध्य प्रदेश	22.7866	77.6811	16808
1275068	Burhanpur	Burhanpur	Burhanpur	Burhanpur	Madhya Pradesh	मध्य प्रदेश	21.3087	76.2303	210886
1275066	Burhar	बुढ़ार	Shahdol	Shahdol	Madhya Pradesh	मध्य प्रदेश	23.2149	81.5320	19289
1277671	Buxwaha	बक्षवाहा	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	24.2511	79.2862	10216
10431980	Buzurg	Buzurg	Gwalior	Gwalior	Madhya Pradesh	मध्य प्रदेश	25.8904	78.3453	13868
1274943	Chachaura	Chachaura	Guna	Guna	Madhya Pradesh	मध्य प्रदेश	24.1758	76.9996	21860
8740333	Chakghat	Chakghat	Rewa	Rewa	Madhya Pradesh	मध्य प्रदेश	25.0428	81.7281	10678
10210427	Chandameta	Chandameta	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.1909	78.7303	16497
1274755	Chanderi	चंदेरी	Ashoknagar	Ashoknagar	Madhya Pradesh	मध्य प्रदेश	24.7131	78.1381	33081
1274747	Chandia	Chandia	Umaria District	Umaria District	Madhya Pradesh	मध्य प्रदेश	23.6565	80.7091	15891
1274735	Chandla	Chandla	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	25.0715	80.1929	12838
1274484	Chaurai	Chaurai	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.0546	79.2519	12956
1274364	Chhanera	Chhanera	Khandwa district	Khandwa district	Madhya Pradesh	मध्य प्रदेश	21.9610	76.6949	22052
1274357	Chhapera	Chhapera	Rajgarh	Rajgarh	Madhya Pradesh	मध्य प्रदेश	23.8948	76.4538	8501
1274337	Chhatarpur	छतरपुर	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	24.9177	79.5887	142128
1274304	Chhindwara	Chhindwara	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.0570	78.9396	175052
1274267	Chichli	चिच्ली	Narsimhapur	Narsimhapur	Madhya Pradesh	मध्य प्रदेश	22.8336	78.8261	10225
1274262	Chicholi	Chicholi	Betul	Betul	Madhya Pradesh	मध्य प्रदेश	22.0123	77.6710	9282
10210206	Chikhli Kalan	Chikhli Kalan	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.2152	78.7430	9840
1273978	Churhat	चुरहट	Sidhi	Sidhi	Madhya Pradesh	मध्य प्रदेश	24.4274	81.6695	14962
1273756	Daboh	Daboh	Bhind	Bhind	Madhya Pradesh	मध्य प्रदेश	26.0024	78.8766	18298
1273751	Dabra	Dabra	Gwalior	Gwalior	Madhya Pradesh	मध्य प्रदेश	25.8857	78.3322	61277
1273319	Dahi	Dahi	Dhar	Dhar	Madhya Pradesh	मध्य प्रदेश	22.1122	74.5879	8509
1273587	Damoh	दमोह	Damoh	Damoh	Madhya Pradesh	मध्य प्रदेश	23.8331	79.4419	139561
10535156	Damua	Damua	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.1929	78.4670	24663
1273403	Datia	Datia	Datia	Datia	Madhya Pradesh	मध्य प्रदेश	25.6731	78.4591	100284
10705281	Dehri	Dehri	Dhar	Dhar	Madhya Pradesh	मध्य प्रदेश	22.6676	75.5196	8606
1273300	Dekan	Dekan	Neemuch	Neemuch	Madhya Pradesh	मध्य प्रदेश	24.7064	75.1044	7951
10694048	Deodora	Deodora	Mandla	Mandla	Madhya Pradesh	मध्य प्रदेश	22.6149	80.3616	10008
13353609	Deohra	Deohra	Anuppur	Anuppur	Madhya Pradesh	मध्य प्रदेश	23.1427	81.5961	9686
1273191	Deori Khas	Deori Khas	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	23.3902	79.0163	25632
1273181	Depalpur	Depalpur	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.8510	75.5422	17474
10537522	Devendranagar	Devendranagar	Panna	Panna	Madhya Pradesh	मध्य प्रदेश	24.6169	80.3789	12785
1273066	Dewas	देवस	Dewas	Dewas	Madhya Pradesh	मध्य प्रदेश	22.9658	76.0553	289550
1273006	Dhamnod	Dhamnod	Dhar	Dhar	Madhya Pradesh	मध्य प्रदेश	22.2093	75.4706	32093
1272996	Dhana	Dhana	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	23.7470	78.8623	10641
13353618	Dhanpuri	Dhanpuri	Shahdol	Shahdol	Madhya Pradesh	मध्य प्रदेश	23.1854	81.5551	45156
1272892	Dhar	Dhar	Dhar	Dhar	Madhya Pradesh	मध्य प्रदेश	22.5937	75.2977	93917
1272878	Dharampuri	Dharampuri	Dhar	Dhar	Madhya Pradesh	मध्य प्रदेश	22.1495	75.3444	16363
1272829	Dharni	Dharni	Madhya Pradesh	मध्य प्रदेश	Madhya Pradesh	मध्य प्रदेश	21.5533	76.8897	15761
10506290	Dhodra Mohar	Dhodra Mohar	Betul	Betul	Madhya Pradesh	मध्य प्रदेश	22.2737	77.8855	5956
10210757	Dighawani	Dighawani	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.2061	78.8135	5953
1272540	Dindori	Dindori	Dindori	Dindori	Madhya Pradesh	मध्य प्रदेश	22.9414	81.0798	21323
13353606	Dola	Dola	Anuppur	Anuppur	Madhya Pradesh	मध्य प्रदेश	23.2209	82.1332	9273
13353607	Dumar Kachhar	Dumar Kachhar	Anuppur	Anuppur	Madhya Pradesh	मध्य प्रदेश	23.1687	82.1113	9480
1272093	Eklahra	Eklahra	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.2035	78.6893	7975
1275582	Etawa	Etawa	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	24.1835	78.2029	55185
1271847	Gadarwara	Gadarwara	Narsimhapur	Narsimhapur	Madhya Pradesh	मध्य प्रदेश	22.9235	78.7849	47604
1271396	Gairtganj	Gairtganj	Raisen	Raisen	Madhya Pradesh	मध्य प्रदेश	23.4102	78.2208	18184
10530673	Gamharia	Gamharia	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	23.8597	78.8139	7984
6980999	Gandhisagar Colony	Gandhisagar Colony	Mandsaur	Mandsaur	Madhya Pradesh	मध्य प्रदेश	24.6905	75.5668	7178
1271563	Garhakota	Garhakota	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	23.7791	79.1432	32726
10493510	Garhi	Garhi	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	25.0449	79.6882	13625
1271509	Garot	Garot	Mandsaur	Mandsaur	Madhya Pradesh	मध्य प्रदेश	24.3234	75.6520	15122
10697739	Garra	Garra	Balaghat	Balaghat	Madhya Pradesh	मध्य प्रदेश	21.8092	80.1411	5533
1271449	Gautampura	Gautampura	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.9866	75.5192	14584
1271374	Ghansor	Ghansor	Seoni	Seoni	Madhya Pradesh	मध्य प्रदेश	22.6598	79.9501	7120
1271314	Ghaura	Ghaura	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	24.5059	79.0781	13301
1271287	Ghogaon	Ghogaon	Khargone	Khargone	Madhya Pradesh	मध्य प्रदेश	21.9162	75.7473	11054
10209342	Ghoradongri	Ghoradongri	Betul	Betul	Madhya Pradesh	मध्य प्रदेश	22.1243	77.9997	9745
1271093	Gogapur	Gogapur	Ujjain	Ujjain	Madhya Pradesh	मध्य प्रदेश	23.5575	75.5166	7608
1271083	Gohad	गोहद	Bhind	Bhind	Madhya Pradesh	मध्य प्रदेश	26.4328	78.4420	58939
10689363	Golkhera	Golkhera	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.4382	75.6600	5409
1270903	Gormi	गोरमी	Bhind	Bhind	Madhya Pradesh	मध्य प्रदेश	26.6003	78.5119	20841
10541309	Gotegaon	Gotegaon	Narsimhapur	Narsimhapur	Madhya Pradesh	मध्य प्रदेश	23.0289	79.4823	28074
1270856	Govindgarh	Govindgarh	Rewa	Rewa	Madhya Pradesh	मध्य प्रदेश	24.3785	81.2964	10547
1270711	Guna	गुणा	Guna	Guna	Madhya Pradesh	मध्य प्रदेश	24.6469	77.3113	180935
1270640	Gurh	Gurh	Rewa	Rewa	Madhya Pradesh	मध्य प्रदेश	24.5026	81.5004	14608
1270583	Gwalior	ग्वालियर	Gwalior	Gwalior	Madhya Pradesh	मध्य प्रदेश	26.2298	78.1734	1054420
8432864	Hanumana	Hanumana	Rewa	Rewa	Madhya Pradesh	मध्य प्रदेश	24.7789	82.0960	16771
1270375	Harda	Harda	Harda	Harda	Madhya Pradesh	मध्य प्रदेश	22.3441	77.0954	74268
10543412	Harduli	Harduli	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	22.9278	79.9030	7682
1270291	Harpalpur	Harpalpur	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	25.2877	79.3328	18529
1270286	Harrai	हर्रई	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.6143	79.2221	11000
1270190	Hat Piplia	Hat Piplia	Dewas	Dewas	Madhya Pradesh	मध्य प्रदेश	22.7695	76.2999	17419
1270192	Hatod	Hatod	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.7938	75.7393	10425
1270185	Hatta	Hatta	Damoh	Damoh	Madhya Pradesh	मध्य प्रदेश	24.1341	79.6012	32465
10533298	Hatwans	Hatwans	Narmadapuram district	Narmadapuram district	Madhya Pradesh	मध्य प्रदेश	22.7683	78.3464	12295
1270082	Hindoria	हिन्दोरिया	Damoh	Damoh	Madhya Pradesh	मध्य प्रदेश	23.9034	79.5686	16001
10697827	Hirapur	Hirapur	Balaghat	Balaghat	Madhya Pradesh	मध्य प्रदेश	21.8419	80.2400	6315
10456502	Hirdepur	Hirdepur	Damoh	Damoh	Madhya Pradesh	मध्य प्रदेश	23.8272	79.4235	8100
1269110	Iawar	Iawar	Sehore	Sehore	Madhya Pradesh	मध्य प्रदेश	23.0094	76.5007	8206
1269824	Ichhawar	Ichhawar	Sehore	Sehore	Madhya Pradesh	मध्य प्रदेश	23.0282	77.0173	15221
1269801	Iklehra	Iklehra	Dewas	Dewas	Madhya Pradesh	मध्य प्रदेश	23.1467	76.3904	8969
1269757	Indargarh	Indargarh	Datia	Datia	Madhya Pradesh	मध्य प्रदेश	25.9109	78.5619	23045
1269743	Indore	इंदौर	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.7179	75.8333	1994397
1269685	Isagarh	Isagarh	Ashoknagar	Ashoknagar	Madhya Pradesh	मध्य प्रदेश	24.8391	77.8827	12583
1269653	Itarsi	Itarsi	Narmadapuram district	Narmadapuram district	Madhya Pradesh	मध्य प्रदेश	22.6148	77.7622	100574
1269633	Jabalpur	जबलपुर	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.1670	79.9501	1081677
1269631	Jabera	Jabera	Damoh	Damoh	Madhya Pradesh	मध्य प्रदेश	23.5582	79.6780	6806
1269503	Jaisinghnagar	Jaisinghnagar	Shahdol	Shahdol	Madhya Pradesh	मध्य प्रदेश	23.6858	81.3909	8233
1269495	Jaithari	Jaithari	Raisen	Raisen	Madhya Pradesh	मध्य प्रदेश	23.2086	78.6149	8386
11185497	Jaithari	Jaithari	Anuppur	Anuppur	Madhya Pradesh	मध्य प्रदेश	23.0405	81.7976	8396
10542380	Jaitwari	Jaitwari	Satna	Satna	Madhya Pradesh	मध्य प्रदेश	24.7237	80.8613	9685
1269377	Jamai	Jamai	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.1964	78.5919	22587
1269217	Jaora	जावरा	Ratlam	Ratlam	Madhya Pradesh	मध्य प्रदेश	23.6378	75.1271	74907
1269153	Jatara	Jatara	Tikamgarh	Tikamgarh	Madhya Pradesh	मध्य प्रदेश	25.0096	79.0487	17499
1269126	Jawad	जावद	Neemuch	Neemuch	Madhya Pradesh	मध्य प्रदेश	24.5992	74.8626	17129
1269053	Jhabua	Jhabua	Jhabua	Jhabua	Madhya Pradesh	मध्य प्रदेश	22.7677	74.5909	35753
10472256	Jhundpura	Jhundpura	Morena	Morena	Madhya Pradesh	मध्य प्रदेश	26.3473	77.5010	9803
1268893	Jiran	Jiran	Neemuch	Neemuch	Madhya Pradesh	मध्य प्रदेश	24.3087	74.8909	11518
8740793	Jirapur	Jirapur	Rajgarh	Rajgarh	Madhya Pradesh	मध्य प्रदेश	24.0214	76.3764	21724
10517591	Jiraun Kasba	Jiraun Kasba	Niwari	Niwari	Madhya Pradesh	मध्य प्रदेश	25.1210	78.6560	9426
1268875	Jobat	जोबट	Alirajpur	Alirajpur	Madhya Pradesh	मध्य प्रदेश	22.4160	74.5683	11976
1268823	Jora	Jora	Morena	Morena	Madhya Pradesh	मध्य प्रदेश	26.3421	77.8092	42153
10431234	Jora Khurd	Jora Khurd	Morena	Morena	Madhya Pradesh	मध्य प्रदेश	26.4893	77.9758	32087
1268624	Kailaras	Kailaras	Morena	Morena	Madhya Pradesh	मध्य प्रदेश	26.3050	77.6160	25920
1268615	Kaimori	कीमोर	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.3847	79.7442	20154
10548728	Kaimur	Kaimur	Katni	Katni	Madhya Pradesh	मध्य प्रदेश	24.0544	80.6136	19343
10537433	Kakarati	Kakarati	Panna	Panna	Madhya Pradesh	मध्य प्रदेश	24.5639	80.2659	8452
1268177	Kanar	Kanar	Agar Malwa	Agar Malwa	Madhya Pradesh	मध्य प्रदेश	23.6721	76.1708	10458
1268007	Kannod	Kannod	Dewas	Dewas	Madhya Pradesh	मध्य प्रदेश	22.6676	76.7429	17744
1267974	Kantaphor	Kantaphor	Dewas	Dewas	Madhya Pradesh	मध्य प्रदेश	22.5766	76.5596	10405
1267794	Kareli	Kareli	Narsimhapur	Narsimhapur	Madhya Pradesh	मध्य प्रदेश	22.9153	79.0638	29929
1267786	Karera	Karera	Shivpuri	Shivpuri	Madhya Pradesh	मध्य प्रदेश	25.4581	78.1358	28705
6991400	Kari	Kari	Tikamgarh	Tikamgarh	Madhya Pradesh	मध्य प्रदेश	24.8368	78.8665	10409
10458104	Karmeta	Karmeta	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.2072	79.8962	14452
10801076	Karnawad	Karnawad	Dewas	Dewas	Madhya Pradesh	मध्य प्रदेश	22.7361	76.2439	11266
1267680	Karrapur	Karrapur	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	23.9489	78.8658	10647
1267558	Kasrawad	Kasrawad	Khargone	Khargone	Madhya Pradesh	मध्य प्रदेश	22.1274	75.6110	22750
1267537	Katangi	Katangi	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.4412	79.7962	19040
1267538	Katangi	Katangi	Balaghat	Balaghat	Madhya Pradesh	मध्य प्रदेश	21.7737	79.8051	15321
13353605	Kelhauri	Kelhauri	Anuppur	Anuppur	Madhya Pradesh	मध्य प्रदेश	23.1873	81.6310	8796
1267271	Keolari	Keolari	Seoni	Seoni	Madhya Pradesh	मध्य प्रदेश	22.3697	79.9060	9654
1267203	Khachrod	Khachrod	Ujjain	Ujjain	Madhya Pradesh	मध्य प्रदेश	23.4232	75.2819	34191
10694035	Khairi	Khairi	Mandla	Mandla	Madhya Pradesh	मध्य प्रदेश	22.5983	80.3924	6438
1267154	Khajuraho Group of Monuments	खजुराहो	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	24.8481	79.9335	25662
10674758	Khamaria	Khamaria	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.2129	80.0313	9839
1267031	Khandwa	खंडवा	Khandwa district	Khandwa district	Madhya Pradesh	मध्य प्रदेश	21.8243	76.3509	200738
1267023	Khaniadhana	Khaniadhana	Shivpuri	Shivpuri	Madhya Pradesh	मध्य प्रदेश	25.0298	78.1271	15877
10534080	Khanr	Khanr	Shahdol	Shahdol	Madhya Pradesh	मध्य प्रदेश	24.1808	81.2857	10653
1266931	Khargapur	Khargapur	Tikamgarh	Tikamgarh	Madhya Pradesh	मध्य प्रदेश	24.8230	79.1440	14813
1266928	Khargone	Khargone	Khargone	Khargone	Madhya Pradesh	मध्य प्रदेश	21.8229	75.6139	116150
1266847	Khategaon	Khategaon	Dewas	Dewas	Madhya Pradesh	मध्य प्रदेश	22.5957	76.9133	25413
1266731	Khilchipur	Khilchipur	Rajgarh	Rajgarh	Madhya Pradesh	मध्य प्रदेश	24.0394	76.5780	18928
1266710	Khirkiya	खिरकिया	Harda	Harda	Madhya Pradesh	मध्य प्रदेश	22.1673	76.8614	22737
13353598	Khor	Khor	Neemuch	Neemuch	Madhya Pradesh	मध्य प्रदेश	24.5924	74.8147	5683
1266632	Khujner	Khujner	Rajgarh	Rajgarh	Madhya Pradesh	मध्य प्रदेश	23.7860	76.6177	10785
1266620	Khurai	Khurai	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	24.0437	78.3301	51108
1266496	Kirnapur	Kirnapur	Balaghat	Balaghat	Madhya Pradesh	मध्य प्रदेश	21.6259	80.3314	6137
13353619	Kolar	Kolar	Bhopal	Bhopal	Madhya Pradesh	मध्य प्रदेश	23.1648	77.4189	87882
1266302	Kolaras	Kolaras	Shivpuri	Shivpuri	Madhya Pradesh	मध्य प्रदेश	25.2193	77.6117	19781
1266092	Korwai	Korwai	Vidisha	Vidisha	Madhya Pradesh	मध्य प्रदेश	24.1177	78.0401	15136""",
        """10697837	Kosmi	Kosmi	Balaghat	Balaghat	Madhya Pradesh	मध्य प्रदेश	21.8045	80.2068	8970
1266028	Kotar	Kotar	Satna	Satna	Madhya Pradesh	मध्य प्रदेश	24.6980	80.9807	7520
1265983	Kothi	Kothi	Satna	Satna	Madhya Pradesh	मध्य प्रदेश	24.7526	80.7775	8793
1265943	Kothri Kalan	Kothri Kalan	Sehore	Sehore	Madhya Pradesh	मध्य प्रदेश	23.0722	76.8296	10526
1265964	Kotma	Kotma	Anuppur	Anuppur	Madhya Pradesh	मध्य प्रदेश	23.2038	81.9790	31756
1265901	Kotwa	Kotwa	Rewa	Rewa	Madhya Pradesh	मध्य प्रदेश	25.0308	81.3191	13916
1265766	Kukdeshwar	Kukdeshwar	Neemuch	Neemuch	Madhya Pradesh	मध्य प्रदेश	24.4828	75.2675	11956
1265752	Kukshi	Kukshi	Dhar	Dhar	Madhya Pradesh	मध्य प्रदेश	22.2068	74.7579	28331
1265670	Kumbhraj	Kumbhraj	Guna	Guna	Madhya Pradesh	मध्य प्रदेश	24.3734	77.0484	19707
8740787	Kurwai	Kurwai	Vidisha	Vidisha	Madhya Pradesh	मध्य प्रदेश	24.1172	78.0383	15487
1265337	Ladhaura	Ladhaura	Tikamgarh	Tikamgarh	Madhya Pradesh	मध्य प्रदेश	25.0729	78.8675	12974
1265311	Lahar	Lahar	Bhind	Bhind	Madhya Pradesh	मध्य प्रदेश	26.1940	78.9414	35674
1265233	Lakhnadon	Lakhnadon	Seoni	Seoni	Madhya Pradesh	मध्य प्रदेश	22.6005	79.6009	17302
1265084	Lanji	Lanji	Balaghat	Balaghat	Madhya Pradesh	मध्य प्रदेश	21.5018	80.5406	13558
10689459	Lassodyameri	Lassodyameri	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.7832	75.9126	10225
8741091	Lateri	Lateri	Vidisha	Vidisha	Madhya Pradesh	मध्य प्रदेश	24.0609	77.4104	18844
1265005	Lauri	Lauri	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	25.1396	80.0011	22002
1264949	Leteri	Leteri	Vidisha	Vidisha	Madhya Pradesh	मध्य प्रदेश	24.0598	77.4086	15519
10689662	Limbodi	Limbodi	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.6666	75.8900	9488
1264860	Lodhikheda	Lodhikheda	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	21.5824	78.8591	9994
8475945	Loharda	लोहर्दा	Dewas	Dewas	Madhya Pradesh	मध्य प्रदेश	22.5918	76.5957	9202
10210925	Loniya	Loniya	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.0618	78.9126	14989
1264653	Machalpur	Machalpur	Rajgarh	Rajgarh	Madhya Pradesh	मध्य प्रदेश	24.1277	76.3167	9476
1264568	Madhogarh	Madhogarh	Satna	Satna	Madhya Pradesh	मध्य प्रदेश	24.5640	80.9113	5249
10493516	Maharajpur	Maharajpur	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	25.0194	79.7319	23328
1264385	Maheshwar	महेश्वर	Khargone	Khargone	Madhya Pradesh	मध्य प्रदेश	22.1759	75.5871	24411
1264383	Mahgawan	Mahgawan	Bhind	Bhind	Madhya Pradesh	मध्य प्रदेश	26.4947	78.6159	21335
10501230	Mahragaon	Mahragaon	Narmadapuram district	Narmadapuram district	Madhya Pradesh	मध्य प्रदेश	22.6061	77.7563	5625
1264317	Maihar	Maihar	Satna	Satna	Madhya Pradesh	मध्य प्रदेश	24.2659	80.7606	40192
8432857	Majhauli	Majhauli	Sidhi	Sidhi	Madhya Pradesh	मध्य प्रदेश	24.1197	81.6300	11892
1264250	Majhgawan	Majhgawan	Satna	Satna	Madhya Pradesh	मध्य प्रदेश	24.9213	80.8075	8290
1264244	Majholi	मझोली	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.5011	79.9240	13210
1264200	Makron	Makron	Ujjain	Ujjain	Madhya Pradesh	मध्य प्रदेश	23.5067	76.0748	11678
10530675	Makronia	Makronia	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	23.8477	78.7990	23861
1264198	Maksi	Maksi	Shajapur	Shajapur	Madhya Pradesh	मध्य प्रदेश	23.2600	76.1457	20094
13353617	Malajkhand	Malajkhand	Balaghat	Balaghat	Madhya Pradesh	मध्य प्रदेश	22.0516	80.7157	34176
10431325	Malanpur	Malanpur	Bhind	Bhind	Madhya Pradesh	मध्य प्रदेश	26.3572	78.2870	7492
1264099	Malhargarh	Malhargarh	Mandsaur	Mandsaur	Madhya Pradesh	मध्य प्रदेश	24.2829	74.9902	8332
1263949	Manasa	Manasa	Neemuch	Neemuch	Madhya Pradesh	मध्य प्रदेश	24.4776	75.1410	26551
1263940	Manawar	Manawar	Dhar	Dhar	Madhya Pradesh	मध्य प्रदेश	22.2357	75.0892	30393
10458110	Mandai	Mandai	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.2191	79.9855	6743
7279752	Mandideep	Mandideep	Raisen	Raisen	Madhya Pradesh	मध्य प्रदेश	23.0817	77.5333	59654
1263852	Mandla	Mandla	Mandla	Mandla	Madhya Pradesh	मध्य प्रदेश	22.5988	80.3712	55133
1263850	Mandleshwar	Mandleshwar	Khargone	Khargone	Madhya Pradesh	मध्य प्रदेश	22.1760	75.6599	12343
1263834	Mandsaur	मंदसौर	Mandsaur	Mandsaur	Madhya Pradesh	मध्य प्रदेश	24.0718	75.0699	141667
1263833	Mandu	Mandu	Dhar	Dhar	Madhya Pradesh	मध्य प्रदेश	22.3412	75.4013	10657
10674762	Manegaon	Manegaon	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.2062	80.0123	12599
1263764	Mangawan	Mangawan	Rewa	Rewa	Madhya Pradesh	मध्य प्रदेश	24.6675	81.5464	13700
1263760	Manglya	Manglya	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.8146	75.9258	10393
1263636	Manpur	Manpur	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.4315	75.6211	7621
1263309	Mau	Mau	Bhind	Bhind	Madhya Pradesh	मध्य प्रदेश	26.2658	78.6711	20147
1263300	Mauganj	Mauganj	Rewa	Rewa	Madhya Pradesh	मध्य प्रदेश	24.6672	81.8734	26420
12519107	Meghnagar	Meghnagar	Jhabua	Jhabua	Madhya Pradesh	मध्य प्रदेश	22.9066	74.5416	12929
8457516	Mehidpur	Mehidpur	Ujjain	Ujjain	Madhya Pradesh	मध्य प्रदेश	23.4888	75.6580	34362
1263080	Mhow	महू	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.5589	75.7654	81702
1263057	Mihona	मिहोना	Bhind	Bhind	Madhya Pradesh	मध्य प्रदेश	26.2837	78.9805	16935
1262891	Mohgaon	Mohgaon	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	21.6394	78.7364	10446
1262783	Morar	Morar	Gwalior	Gwalior	Madhya Pradesh	मध्य प्रदेश	26.2264	78.2248	48464
1262771	Morena	मुरैना	Morena	Morena	Madhya Pradesh	मध्य प्रदेश	26.4989	77.9953	200482
1262534	Multai	मुल्ताई	Betul	Betul	Madhya Pradesh	मध्य प्रदेश	21.7746	78.2576	29976
1262504	Mundi	मुन्दी	Khandwa district	Khandwa district	Madhya Pradesh	मध्य प्रदेश	22.0669	76.4933	12889
1262485	Mungaoli	Mungaoli	Ashoknagar	Ashoknagar	Madhya Pradesh	मध्य प्रदेश	24.4084	78.0959	26192
1262395	Murwara	Murwara	Katni	Katni	Madhya Pradesh	मध्य प्रदेश	23.8378	80.3940	221883
1262209	Nagda	Nagda	Ujjain	Ujjain	Madhya Pradesh	मध्य प्रदेश	23.4583	75.4176	103501
1262187	Nagod	Nagod	Satna	Satna	Madhya Pradesh	मध्य प्रदेश	24.5692	80.5881	22568
13353601	Nagri	Nagri	Mandsaur	Mandsaur	Madhya Pradesh	मध्य प्रदेश	23.8477	75.1443	7034
1262134	Naigarhi	Naigarhi	Rewa	Rewa	Madhya Pradesh	मध्य प्रदेश	24.7869	81.7787	10404
1262116	Nainpur	Nainpur	Mandla	Mandla	Madhya Pradesh	मध्य प्रदेश	22.4300	80.1056	24914
1262060	Nal Khera	Nal Khera	Agar Malwa	Agar Malwa	Madhya Pradesh	मध्य प्रदेश	23.8360	76.2432	16690
1262020	Namli	Namli	Ratlam	Ratlam	Madhya Pradesh	मध्य प्रदेश	23.4611	75.0604	9774
1261900	Nanpur	Nanpur	Alirajpur	Alirajpur	Madhya Pradesh	मध्य प्रदेश	22.2702	74.5271	5632
1261871	Naraini	Naraini	Madhya Pradesh	मध्य प्रदेश	Madhya Pradesh	मध्य प्रदेश	25.1903	80.4750	15077
1261829	Narayangarh	Narayangarh	Mandsaur	Mandsaur	Madhya Pradesh	मध्य प्रदेश	24.2708	75.0501	10233
1269939	Narmadapuram	नर्मदापुरम	Narmadapuram district	Narmadapuram district	Madhya Pradesh	मध्य प्रदेश	22.7475	77.7274	117988
1261754	Narsimhapur	Narsimhapur	Narsimhapur	Narsimhapur	Madhya Pradesh	मध्य प्रदेश	22.9494	79.1836	59966
1261752	Narsinghgarh	Narsinghgarh	Rajgarh	Rajgarh	Madhya Pradesh	मध्य प्रदेश	23.7076	77.0932	32329
1261736	Narwar	Narwar	Shivpuri	Shivpuri	Madhya Pradesh	मध्य प्रदेश	25.6439	77.9129	19385
1261721	Nasrullahganj	Nasrullahganj	Sehore	Sehore	Madhya Pradesh	मध्य प्रदेश	22.6837	77.2707	23788
10551662	Naurhiya	Naurhiya	Singrauli	Singrauli	Madhya Pradesh	मध्य प्रदेश	24.2069	82.5655	6529
1261517	Nepanagar	Nepanagar	Burhanpur	Burhanpur	Madhya Pradesh	मध्य प्रदेश	21.4538	76.3933	32611
10524858	Nivari	Nivari	Niwari	Niwari	Madhya Pradesh	मध्य प्रदेश	25.3491	78.7997	23724
1261261	Niwas	Niwas	Mandla	Mandla	Madhya Pradesh	मध्य प्रदेश	23.0457	80.4447	8248
1261164	Nowgong	Nowgong	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	25.0614	79.4412	40580
12518993	Nowrozabad	Nowrozabad	Umaria District	Umaria District	Madhya Pradesh	मध्य प्रदेश	23.3522	80.9806	21883
11071412	Omkareshwar	Omkareshwar	Khandwa district	Khandwa district	Madhya Pradesh	मध्य प्रदेश	22.2425	76.1504	10063
1261033	Orchha	ओरछा	Niwari	Niwari	Madhya Pradesh	मध्य प्रदेश	25.3519	78.6403	11511
13353603	Ordnance Factory Itarsi	Ordnance Factory Itarsi	Narmadapuram district	Narmadapuram district	Madhya Pradesh	मध्य प्रदेश	22.5733	77.8653	7878
1260962	Pachmarhi	पचमढ़ी	Narmadapuram district	Narmadapuram district	Madhya Pradesh	मध्य प्रदेश	22.4679	78.4331	12062
1260960	Pachor	Pachor	Rajgarh	Rajgarh	Madhya Pradesh	मध्य प्रदेश	23.7098	76.7339	27396
10210432	Palachaurai	Palachaurai	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.2003	78.6592	7061
10689661	Palda	Palda	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.6800	75.8939	18697
1260734	Palera	पलेरा	Tikamgarh	Tikamgarh	Madhya Pradesh	मध्य प्रदेश	25.0201	79.2282	17493
1260718	Pali	Pali	Umaria District	Umaria District	Madhya Pradesh	मध्य प्रदेश	23.3645	81.0437	22324
1260645	Palsud	Palsud	Barwani	Barwani	Madhya Pradesh	मध्य प्रदेश	21.8262	74.9691	10113
1260612	Panagar	Panagar	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.2854	79.9951	27932
1260548	Pandhana	Pandhana	Khandwa district	Khandwa district	Madhya Pradesh	मध्य प्रदेश	21.6982	76.2249	13694
1260543	Pandhurna	Pandhurna	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	21.5956	78.5263	45479
13353610	Pankhedi	Pankhedi	Shajapur	Shajapur	Madhya Pradesh	मध्य प्रदेश	23.3471	76.8363	11723
1260454	Panna	Panna	Panna	Panna	Madhya Pradesh	मध्य प्रदेश	24.7209	80.1877	59091
1260447	Pansemal	Pansemal	Barwani	Barwani	Madhya Pradesh	मध्य प्रदेश	21.6598	74.6994	12166
1260442	Panth Piplia	Panth Piplia	Mandsaur	Mandsaur	Madhya Pradesh	मध्य प्रदेश	24.1951	75.0060	15070
1260368	Parasia	Parasia	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.1913	78.7590	42786
13353614	Pasan	Pasan	Anuppur	Anuppur	Madhya Pradesh	मध्य प्रदेश	23.1649	81.9286	28447
1260174	Patan	Patan	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.2864	79.6896	14624
1260129	Patharia	पथरिया	Damoh	Damoh	Madhya Pradesh	मध्य प्रदेश	23.8992	79.1939	21026
1260009	Pawai	पवई	Panna	Panna	Madhya Pradesh	मध्य प्रदेश	24.2663	80.1620	14465
1259840	Petlawad	Petlawad	Jhabua	Jhabua	Madhya Pradesh	मध्य प्रदेश	23.0110	74.7977	15174
1462737	Phup Kalan	Phup Kalan	Bhind	Bhind	Madhya Pradesh	मध्य प्रदेश	26.6445	78.8736	12657
1259709	Pichor	Pichor	Shivpuri	Shivpuri	Madhya Pradesh	मध्य प्रदेश	25.1756	78.1886	18127
1259614	Pipalrawan	Pipalrawan	Dewas	Dewas	Madhya Pradesh	मध्य प्रदेश	23.1625	76.4704	9652
1259602	Piparia	Piparia	Narmadapuram district	Narmadapuram district	Madhya Pradesh	मध्य प्रदेश	22.7570	78.3550	48826
1259590	Pipla	Pipla	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	21.5907	78.7349	8595
1259569	Piploda	Piploda	Ratlam	Ratlam	Madhya Pradesh	मध्य प्रदेश	23.6073	74.9420	8294
1259571	Piploda	पिपलोदा	Ujjain	Ujjain	Madhya Pradesh	मध्य प्रदेश	23.3500	75.4333	7719
10689458	Piplya Kumar	Piplya Kumar	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.7685	75.9121	10684
13353600	Pipri	Pipri	Barwani	Barwani	Madhya Pradesh	मध्य प्रदेश	22.0633	75.4009	6821
1259521	Pirthipur	Pirthipur	Niwari	Niwari	Madhya Pradesh	मध्य प्रदेश	25.2084	78.7516	26883
7279595	Pithampur	Pithampur	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.6020	75.6965	126200
1259452	Polaia Kalan	Polaia Kalan	Shajapur	Shajapur	Madhya Pradesh	मध्य प्रदेश	23.2119	76.5529	12268
1259388	Porsa	पोरसा	Morena	Morena	Madhya Pradesh	मध्य प्रदेश	26.6744	78.3708	39669
1259239	Punasa	Punasa	Khandwa district	Khandwa district	Madhya Pradesh	मध्य प्रदेश	22.2351	76.3933	350000
1259056	Raghogarh	Raghogarh	Guna	Guna	Madhya Pradesh	मध्य प्रदेश	24.4432	77.1977	63873
1259034	Rahatgarh	Rahatgarh	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	23.7897	78.3947	31537
1258952	Raisen	Raisen	Raisen	Raisen	Madhya Pradesh	मध्य प्रदेश	23.3303	77.7811	44162
10530672	Rajakheri	Rajakheri	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	23.8593	78.7852	24232
1258875	Rajgarh	Rajgarh	Rajgarh	Rajgarh	Madhya Pradesh	मध्य प्रदेश	24.0083	76.7325	29726
1258876	Rajgarh	Rajgarh	Dhar	Dhar	Madhya Pradesh	मध्य प्रदेश	22.6782	74.9448	17113
1258835	Rajnagar	Rajnagar	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	24.8893	79.9118	14253
1258816	Rajpur	Rajpur	Barwani	Barwani	Madhya Pradesh	मध्य प्रदेश	21.9402	75.1361	20947
10431921	Ramgarh	Ramgarh	Gwalior	Gwalior	Madhya Pradesh	मध्य प्रदेश	25.8906	78.3293	8423
1258606	Rampur	Rampur	Satna	Satna	Madhya Pradesh	मध्य प्रदेश	24.5025	81.0552	13638
1258607	Rampur	Rampur	Sidhi	Sidhi	Madhya Pradesh	मध्य प्रदेश	24.3399	81.4753	11936
1258592	Rampura	Rampura	Neemuch	Neemuch	Madhya Pradesh	मध्य प्रदेश	24.4670	75.4400	18495
1258537	Ranapur	Ranapur	Jhabua	Jhabua	Madhya Pradesh	मध्य प्रदेश	22.6470	74.5212	12371
1258367	Ratangarh	रतनगढ़	Neemuch	Neemuch	Madhya Pradesh	मध्य प्रदेश	24.8167	75.1167	7994
1258342	Ratlam	Ratlam	Ratlam	Ratlam	Madhya Pradesh	मध्य प्रदेश	23.3303	75.0403	264914
10689579	Ravu	Ravu	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.6373	75.8147	36055
1258247	Rehli	Rehli	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	23.6372	79.0627	30329
1258242	Rehti	रहती	Sehore	Sehore	Madhya Pradesh	मध्य प्रदेश	22.7378	77.4340	11611
1258182	Rewa	रीवा	Rewa	Rewa	Madhya Pradesh	मध्य प्रदेश	24.5326	81.2923	235654
13353599	Rosera	Rosera	Narsimhapur	Narsimhapur	Madhya Pradesh	मध्य प्रदेश	22.9421	79.2148	6770
1257928	Sabalgarh	सबलगढ़	Morena	Morena	Madhya Pradesh	मध्य प्रदेश	26.2492	77.4079	40333
1257765	Sailana	Sailana	Ratlam	Ratlam	Madhya Pradesh	मध्य प्रदेश	23.4622	74.9232	11989
1257481	Sanawad	Sanawad	Khargone	Khargone	Madhya Pradesh	मध्य प्रदेश	22.1739	76.0699	38740
1257479	Sanchi	Sanchi	Raisen	Raisen	Madhya Pradesh	मध्य प्रदेश	23.4865	77.7378	8401
13353597	Sangvi	Sangvi	Khargone	Khargone	Madhya Pradesh	मध्य प्रदेश	21.8079	75.6129	5383
1257313	Sanwer	Sanwer	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.9742	75.8271	16150
1257237	Sarangpur	Sarangpur	Rajgarh	Rajgarh	Madhya Pradesh	मध्य प्रदेश	23.5665	76.4731	37435
1256090	Sardarpur	Sardarpur	Dhar	Dhar	Madhya Pradesh	मध्य प्रदेश	22.6655	74.9774	7293
10209444	Sarni	Sarni	Betul	Betul	Madhya Pradesh	मध्य प्रदेश	22.1032	78.1716	86141""",
        """10498962	Satai	Satai	Chhatarpur	Chhatarpur	Madhya Pradesh	मध्य प्रदेश	24.7220	79.6310	10592
10689598	Sater	Sater	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.5705	75.7791	6540
13353612	Satlapur	Satlapur	Raisen	Raisen	Madhya Pradesh	मध्य प्रदेश	23.1130	77.5266	14755
1257022	Satna	Satna	Satna	Satna	Madhya Pradesh	मध्य प्रदेश	24.5773	80.8272	282977
1256990	Satwas	Satwas	Dewas	Dewas	Madhya Pradesh	मध्य प्रदेश	22.5363	76.6845	14108
1257845	Saugor	सागर	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	23.8388	78.7387	274556
1256974	Sausar	Sausar	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	21.6558	78.7967	27459
1256913	Sehore	सीहोर	Sehore	Sehore	Madhya Pradesh	मध्य प्रदेश	23.2000	77.0833	109118
1256854	Sendhwa	सेंधवा	Barwani	Barwani	Madhya Pradesh	मध्य प्रदेश	21.6856	75.0962	56485
1256828	Seondha	सेवढ़ा	Datia	Datia	Madhya Pradesh	मध्य प्रदेश	26.1542	78.7812	23140
1256826	Seoni	Seoni	Seoni	Seoni	Madhya Pradesh	मध्य प्रदेश	22.0850	79.5504	102343
1256824	Seoni Chhapara	Seoni Chhapara	Seoni	Seoni	Madhya Pradesh	मध्य प्रदेश	22.3939	79.5424	15371
1256823	Seoni Malwa	Seoni Malwa	Narmadapuram district	Narmadapuram district	Madhya Pradesh	मध्य प्रदेश	22.4505	77.4665	30100
1256739	Shahdol	शहडोल	Shahdol	Shahdol	Madhya Pradesh	मध्य प्रदेश	23.2936	81.3619	89289
1256734	Shahgarh	Shahgarh	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	24.3136	79.1181	16300
1256716	Shahpur	Shahpur	Sagar	Sagar	Madhya Pradesh	मध्य प्रदेश	23.8937	79.0507	13066
1256717	Shahpur	Shahpur	Dindori	Dindori	Madhya Pradesh	मध्य प्रदेश	23.0245	81.0038	9394
1256720	Shahpur	Shahpur	Burhanpur	Burhanpur	Madhya Pradesh	मध्य प्रदेश	21.2374	76.2256	19719
1256708	Shahpura	Shahpura	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.1366	79.6640	13601
1256693	Shajapur	Shajapur	Shajapur	Shajapur	Madhya Pradesh	मध्य प्रदेश	23.4264	76.2777	69263
1256673	Shamgarh	Shamgarh	Mandsaur	Mandsaur	Madhya Pradesh	मध्य प्रदेश	24.1882	75.6390	24637
1256661	Shamsabad	Shamsabad	Vidisha	Vidisha	Madhya Pradesh	मध्य प्रदेश	23.8149	77.4957	11329
1256593	Sheopur	श्योपुर	Sheopur	Sheopur	Madhya Pradesh	मध्य प्रदेश	25.6647	76.6962	71951
1256451	Shivpuri	शिवपुरी	Shivpuri	Shivpuri	Madhya Pradesh	मध्य प्रदेश	25.4238	77.6622	179977
1256418	Shujalpur	Shujalpur	Shajapur	Shajapur	Madhya Pradesh	मध्य प्रदेश	23.4067	76.7098	51225
1256369	Sidhi	Sidhi	Sidhi	Sidhi	Madhya Pradesh	मध्य प्रदेश	24.4038	81.8795	54331
10689551	Sihasa	Sihasa	Indore	इंदौर	Madhya Pradesh	मध्य प्रदेश	22.7025	75.7788	5050
1256340	Sihora	Sihora	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.4871	80.1040	44048
1256260	Silvani	Silvani	Raisen	Raisen	Madhya Pradesh	मध्य प्रदेश	23.3026	78.4408	18623
1256251	Simaria	सेमरिया	Rewa	Rewa	Madhya Pradesh	मध्य प्रदेश	24.7950	81.1520	14045
1256146	Singoli	सिंगोली	Neemuch	Neemuch	Madhya Pradesh	मध्य प्रदेश	24.9667	75.3000	9523
7279754	Singrauli	सिंगरौली	Singrauli	Singrauli	Madhya Pradesh	मध्य प्रदेश	24.1997	82.6753	220257
10210945	Sirgora	Sirgora	Chhindwara	Chhindwara	Madhya Pradesh	मध्य प्रदेश	22.2063	78.8832	7430
1256072	Sirmaur	Sirmaur	Rewa	Rewa	Madhya Pradesh	मध्य प्रदेश	24.8365	81.3645	11878
1256064	Sironj	Sironj	Vidisha	Vidisha	Madhya Pradesh	मध्य प्रदेश	24.1031	77.6906	52460
1255981	Sitamau	Sitamau	Mandsaur	Mandsaur	Madhya Pradesh	मध्य प्रदेश	24.0147	75.3532	14056
1255887	Sohagi	Sohagi	Rewa	Rewa	Madhya Pradesh	मध्य प्रदेश	24.9818	81.6956	9009
1255884	Sohagpur	Sohagpur	Narmadapuram district	Narmadapuram district	Madhya Pradesh	मध्य प्रदेश	22.7005	78.1952	25040
1255743	Sonkach	Sonkach	Dewas	Dewas	Madhya Pradesh	मध्य प्रदेश	22.9717	76.3467	16545
8740796	Soyatkalan	Soyatkalan	Agar Malwa	Agar Malwa	Madhya Pradesh	मध्य प्रदेश	24.1886	76.1778	14781
10458120	Suhagi	Suhagi	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.2206	79.9569	14787
1255493	Sultanpur	Sultanpur	Raisen	Raisen	Madhya Pradesh	मध्य प्रदेश	23.1381	77.9340	10268
1255301	Susner	सुसनेर	Agar Malwa	Agar Malwa	Madhya Pradesh	मध्य प्रदेश	23.9467	76.0883	16432
1255297	Suthalia	Suthalia	Rajgarh	Rajgarh	Madhya Pradesh	मध्य प्रदेश	23.9955	77.1395	10596
1255285	Suwasra	Suwasra	Mandsaur	Mandsaur	Madhya Pradesh	मध्य प्रदेश	24.0698	75.6523	13304
13353602	Swroop Nagar	Swroop Nagar	Vidisha	Vidisha	Madhya Pradesh	मध्य प्रदेश	23.8273	77.9419	7258
1255187	Tal	Tal	Ratlam	Ratlam	Madhya Pradesh	मध्य प्रदेश	23.7198	75.3851	14913
1255130	Talen	तलेन	Rajgarh	Rajgarh	Madhya Pradesh	मध्य प्रदेश	23.5695	76.7282	10582
1254909	Tarana	Tarana	Ujjain	Ujjain	Madhya Pradesh	मध्य प्रदेश	23.3338	76.0425	24908
10524786	Tarichar Kalan	Tarichar Kalan	Niwari	Niwari	Madhya Pradesh	मध्य प्रदेश	25.4118	78.8900	7674
1254798	Tekanpur	Tekanpur	Gwalior	Gwalior	Madhya Pradesh	मध्य प्रदेश	25.9940	78.2832	13681
1254751	Tendukheda	Tendukheda	Damoh	Damoh	Madhya Pradesh	मध्य प्रदेश	23.3962	79.5395	14399
1254732	Teonthar	त्योंथर	Rewa	Rewa	Madhya Pradesh	मध्य प्रदेश	24.9821	81.6419	17039
1254663	Thandla	Thandla	Jhabua	Jhabua	Madhya Pradesh	मध्य प्रदेश	23.0096	74.5775	15756
1254534	Tikamgarh	Tikamgarh	Tikamgarh	Tikamgarh	Madhya Pradesh	मध्य प्रदेश	24.7433	78.8306	79106
1254447	Timurni	Timurni	Harda	Harda	Madhya Pradesh	मध्य प्रदेश	22.3712	77.2274	22359
1254400	Tirodi	Tirodi	Balaghat	Balaghat	Madhya Pradesh	मध्य प्रदेश	21.6852	79.7191	8870
1254240	Tonk Khurd	Tonk Khurd	Dewas	Dewas	Madhya Pradesh	मध्य प्रदेश	23.0983	76.2155	7979
1254005	Ubaidullahganj	Ubaidullahganj	Raisen	Raisen	Madhya Pradesh	मध्य प्रदेश	22.9983	77.5862	22845
1253984	Udaipura	Udaipura	Raisen	Raisen	Madhya Pradesh	मध्य प्रदेश	23.0743	78.5111	18236
1253914	Ujjain	उज्जयिनी	Ujjain	Ujjain	Madhya Pradesh	मध्य प्रदेश	23.1824	75.7764	515215
1253898	Ukwa	उकवा	Balaghat	Balaghat	Madhya Pradesh	मध्य प्रदेश	21.9710	80.4663	7369
1253863	Umaria	Umaria	Umaria District	Umaria District	Madhya Pradesh	मध्य प्रदेश	23.5247	80.8372	33114
1253796	Umri	Umri	Bhind	Bhind	Madhya Pradesh	मध्य प्रदेश	26.5106	78.9367	9364
1253772	Unchahra	Unchahra	Satna	Satna	Madhya Pradesh	मध्य प्रदेश	24.3825	80.7809	18442
1253754	Unhel	Unhel	Ujjain	Ujjain	Madhya Pradesh	मध्य प्रदेश	23.3379	75.5593	15837
13353604	Vehicle Factory Area Jabalpur	Vehicle Factory Area Jabalpur	Jabalpur	Jabalpur	Madhya Pradesh	मध्य प्रदेश	23.2266	79.9770	8087
1253200	Vidisha	विदिशा	Vidisha	Vidisha	Madhya Pradesh	मध्य प्रदेश	23.5260	77.8109	155951
1252946	Waraseoni	Waraseoni	Balaghat	Balaghat	Madhya Pradesh	मध्य प्रदेश	21.7618	80.0430	27494
1279390	Achalpur	अचलपुर	Amravati Division	Amravati Division	Maharashtra	महाराष्ट्र	21.2567	77.5101	112311
1279228	Ahilyanagar	अहिल्यानगर	Ahmadnagar	Ahmadnagar	Maharashtra	महाराष्ट्र	19.0946	74.7384	367140
1279237	Ahiri	Ahiri	Gadchiroli	Gadchiroli	Maharashtra	महाराष्ट्र	19.4139	80.0036	14609
1279227	Ahmadpur	Ahmadpur	Latur	Latur	Maharashtra	महाराष्ट्र	18.7062	76.9373	43936
7279599	Airoli	Airoli	Thane	Thane	Maharashtra	महाराष्ट्र	19.1510	72.9963	100000
1279154	Ajara	Ajara	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.1160	74.2110	17257
1279147	Akalkot	Akalkot	Solapur	Solapur	Maharashtra	महाराष्ट्र	17.5253	76.2061	40103
10815768	Akalkuva	Akalkuva	Nandurbar	Nandurbar	Maharashtra	महाराष्ट्र	21.5543	74.0192	17840
1279113	Akluj	Akluj	Solapur	Solapur	Maharashtra	महाराष्ट्र	17.8924	75.0214	39972
1279105	Akola	अकोला	Akola	Akola	Maharashtra	महाराष्ट्र	20.7096	76.9981	428857
1279094	Akot	अकोट	Akola	Akola	Maharashtra	महाराष्ट्र	21.0963	77.0588	92637
1279066	Alandi	अलन्दी	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.6776	73.8987	28645
1279027	Alibag	अलिबाग	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.6481	72.8758	20752
1278987	Allapalli	Allapalli	Gadchiroli	Gadchiroli	Maharashtra	महाराष्ट्र	19.4317	80.0638	10772
1278931	Amalner	अमल्नेर	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	21.0398	75.0589	97369
1278871	Ambad	Ambad	Jalna	Jalna	Maharashtra	महाराष्ट्र	19.6130	75.7891	31553
1278862	Ambajogai	Ambajogai	Bid	Bid	Maharashtra	महाराष्ट्र	18.7331	76.3862	74114
1278903	Ambarnath	Ambarnath	Thane	Thane	Maharashtra	महाराष्ट्र	19.2000	73.1667	253475
13353627	Ambepur	Ambepur	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.6883	72.9855	5035
13353637	Ambivali T. Tungartan	Ambivali T. Tungartan	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.8977	73.1729	6497
1278802	Amgaon	Amgaon	Gondiya	Gondiya	Maharashtra	महाराष्ट्र	21.3720	80.3845	10972
1278718	Amravati	अमरावती	Amravati Division	Amravati Division	Maharashtra	महाराष्ट्र	20.9333	77.7500	647057
13353636	Anantpur	Anantpur	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	19.9329	75.0123	6166
1278580	Anjangaon	Anjangaon	Amravati Division	Amravati Division	Maharashtra	महाराष्ट्र	21.1652	77.3091	56380
12382162	Anjani Budruk	अंजनी बुद्रुक	Buldhana	Buldhana	Maharashtra	महाराष्ट्र	20.1722	76.6478	5543
1278534	Anshing	Anshing	Washim	Washim	Maharashtra	महाराष्ट्र	20.0409	77.3150	19000
1278455	Arangaon	Arangaon	Ahmadnagar	Ahmadnagar	Maharashtra	महाराष्ट्र	19.0268	74.7149	29591
8199556	Artist Village	Artist Village	Thane	Thane	Maharashtra	महाराष्ट्र	19.0323	73.0428	6000
1278335	Arvi	Arvi	Wardha	Wardha	Maharashtra	महाराष्ट्र	20.9959	78.2291	42822
1278317	Asangaon	Asangaon	Thane	Thane	Maharashtra	महाराष्ट्र	19.4387	73.3059	13104
1278296	Ashta	आष्टा	Sangli	Sangli	Maharashtra	महाराष्ट्र	16.9494	74.4094	37105
1278290	Ashti	Ashti	Jalna	Jalna	Maharashtra	महाराष्ट्र	19.3767	76.2252	13084
1278291	Ashti	Ashti	Bid	Bid	Maharashtra	महाराष्ट्र	18.8052	75.1756	11972
1278149	Aurangabad	औरंगाबाद	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	19.8776	75.3423	1175116
13353676	Aurangabad Cantonment	Aurangabad Cantonment	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	19.8761	75.2916	18051
1278139	Ausa	औसा	Latur	Latur	Maharashtra	महाराष्ट्र	18.2473	76.4993	36118
1277976	Badlapur	बदलापूर	Thane	Thane	Maharashtra	महाराष्ट्र	19.1552	73.2655	174226
1277636	Balapur	Balapur	Akola	Akola	Maharashtra	महाराष्ट्र	20.6661	76.7739	44594
10448743	Balirampur	Balirampur	Nanded	Nanded	Maharashtra	महाराष्ट्र	19.1208	77.3394	11939
1277399	Banda	Banda	Sindhudurg	Sindhudurg	Maharashtra	महाराष्ट्र	15.8118	73.8612	6611
1277091	Baramati	Baramati	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.1517	74.5777	54415
1276856	Barshi	बर्शि	Solapur	Solapur	Maharashtra	महाराष्ट्र	18.2345	75.6928	118722
1276757	Basmat	Basmat	Hingoli	Hingoli	Maharashtra	महाराष्ट्र	19.3287	77.1575	68846
1275539	Beed	बीड	Bid	Bid	Maharashtra	महाराष्ट्र	18.9892	75.7563	146709
10569308	Bela	Bela	Bhandara	Bhandara	Maharashtra	महाराष्ट्र	21.1557	79.6177	5914
1276346	Bhadgaon	Bhadgaon	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	20.6690	75.2294	37214
12503616	Bhadravati	Bhadravati	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	20.1001	79.1144	60565
13353667	Bhagur	Bhagur	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	19.8760	73.8338	12353
1276191	Bhandara	Bhandara	Bhandara	Bhandara	Maharashtra	महाराष्ट्र	21.1682	79.6488	91845
1276014	Bhayandar	भाईंदर	Thane	Thane	Maharashtra	महाराष्ट्र	19.3016	72.8511	809378
1275980	Bhigvan	Bhigvan	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.3007	74.7670	8753
10453817	Bhimnagar	Bhimnagar	Wardha	Wardha	Maharashtra	महाराष्ट्र	20.7243	78.5844	14394
1275901	Bhiwandi	भिवंडी	Thane	Thane	Maharashtra	महाराष्ट्र	19.3002	73.0588	874032
1275865	Bhokar	भोकर	Nanded	Nanded	Maharashtra	महाराष्ट्र	19.2193	77.6696	32899
1275863	Bhokardan	Bhokardan	Jalna	Jalna	Maharashtra	महाराष्ट्र	20.2583	75.7700	24416
10469705	Bhokra	Bhokra	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.2279	79.0680	8602
1275804	Bhoom	भुम	Osmanabad	Osmanabad	Maharashtra	महाराष्ट्र	18.4591	75.6588	18561
1275836	Bhor	Bhor	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.1486	73.8434	18982
1275814	Bhudgaon	Bhudgaon	Sangli	Sangli	Maharashtra	महाराष्ट्र	16.9074	74.5995	15738
1275778	Bhusawal	Bhusawal	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	21.0436	75.7851	187421
13353652	Bhuwaneshwar	Bhuwaneshwar	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.4319	73.1235	8871
1275601	Biloli	बिलोली	Nanded	Nanded	Maharashtra	महाराष्ट्र	18.7738	77.7246	14923
1275487	Birvadi	Birvadi	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.1019	73.5080	8829
1275368	Boisar	बोइसर	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.8036	72.7560	36151
10453824	Borgaon	Borgaon	Wardha	Wardha	Maharashtra	महाराष्ट्र	20.7227	78.6039	19759
1275270	Bori	Bori	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	20.9121	79.0045	12072
13353635	Borivali Tarf Rahur	Borivali Tarf Rahur	Thane	Thane	Maharashtra	महाराष्ट्र	19.3755	73.1792	5780
1275248	Borivli	बोरिवली	Mumbai Suburban	Mumbai Suburban	Maharashtra	महाराष्ट्र	19.2350	72.8598	609617
10571538	Borkheri	Borkheri	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	20.9479	79.0151	13294
1275238	Borlai Panchaitan	Borlai Panchaitan	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.1700	73.0044	6952
10214306	Brahmani	Brahmani	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.2477	78.9065	10341
1275191	Bramhapuri	Bramhapuri	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	20.6111	79.8610	36025
1275117	Buldana	Buldana	Buldhana	Buldhana	Maharashtra	महाराष्ट्र	20.5293	76.1846	67431
1274914	Chakan	Chakan	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.7606	73.8635	41113
1274868	Chalisgaon	Chalisgaon	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	20.4578	75.0160	97551
1463373	Chanaje	Chanaje	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.8613	72.9526	16714
1274693	Chanda	चंद्रपुर	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	19.9508	79.2952	328351
13353666	Chandkapur	Chandkapur	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.2815	79.1042	12077
1274673	Chandor	Chandor	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	20.3306	74.2447	25341
13353646	Chandrapada	Chandrapada	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.3616	72.8818	7750
1274675	Chandur	Chandur	Amravati Division	Amravati Division	Maharashtra	महाराष्ट्र	20.8141	77.9801	19776""",
        """1274676	Chandur	Chandur	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	19.7344	79.1717	26755
1274674	Chandur Bazar	Chandur Bazar	Amravati Division	Amravati Division	Maharashtra	महाराष्ट्र	21.2385	77.7471	18780
1274265	Chicholi	Chicholi	Bhandara	Bhandara	Maharashtra	महाराष्ट्र	21.4693	79.7015	18864
10469677	Chicholi	Chicholi	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.2664	79.1156	18469
1274250	Chikhaldara	Chikhaldara	Amravati Division	Amravati Division	Maharashtra	महाराष्ट्र	21.4004	77.3187	5158
1274237	Chikhli	चिखली	Buldhana	Buldhana	Maharashtra	महाराष्ट्र	20.3505	76.2577	57889
1274175	Chinchani	Chinchani	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.8746	72.6851	14357
1274119	Chiplun	Chiplun	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	17.5334	73.5093	55139
13353663	Chitegaon	Chitegaon	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	19.7584	75.2895	11507
1273992	Chopda	चोपडा	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	21.2458	75.2995	72783
1273765	Dabhol	Dabhol	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	17.5897	73.1800	9142
1273708	Dahanu	Dahanu	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.9678	72.7126	50287
13353653	Dandi	Dandi	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.7982	72.7651	8942
1273512	Dapoli	Dapoli	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	17.7593	73.1882	15713
1273440	Darwha	Darwha	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	20.3102	77.7726	25791
1273434	Daryapur	Daryapur	Amravati Division	Amravati Division	Maharashtra	महाराष्ट्र	20.9249	77.3264	36463
1273397	Dattapur	Dattapur	Amravati Division	Amravati Division	Maharashtra	महाराष्ट्र	20.7808	78.1407	21763
1273383	Daulatabad	Daulatabad	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	19.9361	75.2215	10000
1273374	Daund	दौंड	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.4652	74.5837	49450
1273366	Davrapada	Davrapada	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.7961	73.0778	5389
1272606	Deglur	देगलूर	Nanded	Nanded	Maharashtra	महाराष्ट्र	18.5483	77.5769	54493
1273304	Dehu	देहु	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.7185	73.7664	6133
13353690	Dehu Road	Dehu Road	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.6821	73.7316	48961
13353649	Deogiri	Deogiri	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	20.3188	77.7960	8303
1273232	Deolali	Deolali	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	19.9440	73.8344	54027
1273234	Deolali	Deolali	Ahmadnagar	Ahmadnagar	Maharashtra	महाराष्ट्र	19.4739	74.6206	30997
1273228	Deoli	Deoli	Wardha	Wardha	Maharashtra	महाराष्ट्र	20.6492	78.4802	19288
10214294	Deolimet	Deolimet	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.1580	78.9679	14545
1273203	Deori	Deori	Gondiya	Gondiya	Maharashtra	महाराष्ट्र	21.0677	80.3675	14579
10519399	Desaiganj	Desaiganj	Gadchiroli	Gadchiroli	Maharashtra	महाराष्ट्र	20.6235	79.9645	28781
1273136	Deulgaon Raja	Deulgaon Raja	Buldhana	Buldhana	Maharashtra	महाराष्ट्र	20.0176	76.0375	30827
1273078	Devrukh	Devrukh	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	17.0672	73.6152	12689
10569311	Dhanal	Dhanal	Bhandara	Bhandara	Maharashtra	महाराष्ट्र	21.1514	79.5424	6339
10448744	Dhanegaon	Dhanegaon	Nanded	Nanded	Maharashtra	महाराष्ट्र	19.1273	77.3371	9809
1272874	Dharangaon	धरणगाव	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	21.0119	75.2741	35375
1261012	Dharashiv	उस्मानाबाद	Osmanabad	Osmanabad	Maharashtra	महाराष्ट्र	18.1816	76.0389	112085
1272857	Dharmabad	Dharmabad	Nanded	Nanded	Maharashtra	महाराष्ट्र	18.8912	77.8494	33741
1272819	Dharur	Dharur	Bid	Bid	Maharashtra	महाराष्ट्र	18.8202	76.1094	20417
13353628	Dhatau	Dhatau	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.4280	73.1514	5066
1272691	Dhule	धुले	Dhule	Dhule	Maharashtra	महाराष्ट्र	20.9013	74.7774	375559
1272596	Digras	Digras	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	20.1035	77.7185	44767
1272423	Dombivali	डोंबिवली	Thane	Thane	Maharashtra	महाराष्ट्र	19.2167	73.0833	1247327
1272411	Dondaicha	Dondaicha	Dhule	Dhule	Maharashtra	महाराष्ट्र	21.3236	74.5680	46767
1272307	Dudhani	Dudhani	Solapur	Solapur	Maharashtra	महाराष्ट्र	17.3579	76.3669	12735
1272177	Durgapur	Durgapur	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	20.0054	79.3027	18561
10688519	Dyane	Dyane	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	20.5674	74.5285	49192
13353658	Eklahare	Eklahare	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	19.9801	73.8823	9376
1272025	Erandol	एरंडोल	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	20.9221	75.3264	31071
1271975	Faizpur	Faizpur	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	21.1677	75.8601	26602
10699499	Fulchur	Fulchur	Gondiya	Gondiya	Maharashtra	महाराष्ट्र	21.4370	80.2045	5480
1271834	Gadhinglaj	गडहिंग्लज	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.2229	74.3501	27185
13353670	Gandhinagar	Gandhinagar	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.7071	74.3005	12601
13353655	Ganeshpur	Ganeshpur	Bhandara	Bhandara	Maharashtra	महाराष्ट्र	21.1503	79.6442	9192
1271688	Gangakher	Gangakher	Parbhani	Parbhani	Maharashtra	महाराष्ट्र	18.9696	76.7495	49891
1271680	Gangapur	Gangapur	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	19.6972	75.0105	27745
1271558	Garhchiroli	Garhchiroli	Gadchiroli	Gadchiroli	Maharashtra	महाराष्ट्र	20.1806	80.0052	54152
1271413	Gevrai	Gevrai	Bid	Bid	Maharashtra	महाराष्ट्र	19.2637	75.7501	33562
1271343	Ghatanji	Ghatanji	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	20.1418	78.3133	21293
1271250	Ghoti Budrukh	Ghoti Budrukh	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	19.7164	73.6282	24838
1271244	Ghugus	Ghugus	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	19.9381	79.1119	32654
13353680	Ghulewadi	Ghulewadi	Ahmadnagar	Ahmadnagar	Maharashtra	महाराष्ट्र	19.6031	74.1936	21860
13353682	Godoli	Godoli	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.6718	74.0129	22517
13353650	Gokul Shirgaon	Gokul Shirgaon	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.6434	74.2741	8623
10523631	Gokunda	Gokunda	Nanded	Nanded	Maharashtra	महाराष्ट्र	19.6071	78.2007	11600
10878260	Gond Pipri	Gond Pipri	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	19.7150	79.6862	8474
1270990	Gondia	गोंदिया	Gondiya	Gondiya	Maharashtra	महाराष्ट्र	21.4603	80.1920	132813
1270937	Gorai	Gorai	Mumbai Suburban	Mumbai Suburban	Maharashtra	महाराष्ट्र	19.2500	72.7833	29107
1270914	Goregaon	Goregaon	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.1548	73.2915	7155
1270554	Hadgaon	Hadgaon	Nanded	Nanded	Maharashtra	महाराष्ट्र	19.4955	77.6586	27433
13353657	Hajarmachi	Hajarmachi	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.3143	74.2311	9317
1270304	Harnai	Harnai	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	17.8134	73.0967	7144
1270077	Hinganghat	Hinganghat	Wardha	Wardha	Maharashtra	महाराष्ट्र	20.5487	78.8398	101805
1270072	Hingoli	हिंगोली	Hingoli	Hingoli	Maharashtra	महाराष्ट्र	19.7146	77.1424	85103
7289823	Hinjawadi	हिंजवडी	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.5934	73.7298	11459
1270048	Hirapur Hamesha	Hirapur Hamesha	Bhandara	Bhandara	Maharashtra	महाराष्ट्र	21.5555	79.7858	6069
10469872	Hudkeshwar Buzurg	Hudkeshwar Buzurg	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.0824	79.1274	24499
13353684	Hupari	Hupari	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.6167	74.4044	28953
1269834	Ichalkaranji	इचलकरंजी	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.6912	74.4605	287353
1269810	Igatpuri	इगतपुरी	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	19.6952	73.5626	35461
1269761	Indapur	Indapur	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.3000	73.2500	26752
1269762	Indapur	Indapur	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.1153	75.0289	25515
10873317	Isapur	Isapur	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	19.8836	79.3260	9398
1269502	Jaisingpur	Jaisingpur	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.7764	74.5536	48510
1269407	Jalgaon	जलगाँव	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	21.0029	75.5660	460228
1269410	Jalgaon	Jalgaon	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	17.7403	73.1909	5822
1269406	Jalgaon Jamod	जलगाँव जामोद	Buldhana	Buldhana	Maharashtra	महाराष्ट्र	21.0519	76.5346	28276
1269395	Jalna	Jalna	Jalna	Jalna	Maharashtra	महाराष्ट्र	19.8410	75.8864	285577
13353678	Jalochi	Jalochi	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.1566	74.6071	19346
1269327	Jamkhed	Jamkhed	Ahmadnagar	Ahmadnagar	Maharashtra	महाराष्ट्र	18.7352	75.3134	34017
1269315	Jamner	Jamner	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	20.8095	75.7777	46762
13353648	Jasai	Jasai	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.9319	73.0189	8234
1269106	Jawhar	Jawhar	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.9121	73.2268	12082
1269087	Jejuri	Jejuri	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.2766	74.1601	14515
1268896	Jintur	Jintur	Parbhani	Parbhani	Maharashtra	महाराष्ट्र	19.6119	76.6874	44291
1268761	Junnar	जुन्नर	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	19.2081	73.8752	25997
13353688	Kabnur	Kabnur	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.7017	74.4395	38146
1268651	Kagal	Kagal	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.5770	74.3154	34106
1268628	Kaij	Kaij	Bid	Bid	Maharashtra	महाराष्ट्र	18.7136	76.0672	30704
1268484	Kalamb	Kalamb	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	19.0444	73.9555	27287
1268480	Kalamnuri	Kalamnuri	Hingoli	Hingoli	Maharashtra	महाराष्ट्र	19.6739	77.3115	24784
1268460	Kalas	Kalas	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.1724	74.7905	14858
13353675	Kalher	Kalher	Thane	Thane	Maharashtra	महाराष्ट्र	19.2472	73.0152	15573
1268489	Kallam	Kallam	Osmanabad	Osmanabad	Maharashtra	महाराष्ट्र	18.5751	76.0219	25713
1268344	Kalmeshwar	Kalmeshwar	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.2322	78.9199	19578
8442966	Kalombe	Kalombe	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.6633	74.2116	10138
1268308	Kalundri	Kalundri	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.9802	73.1271	8101
1268295	Kalyan	Kalyan	Thane	Thane	Maharashtra	महाराष्ट्र	19.2437	73.1355	1262255
8441290	Kamatgi	Kamatgi	Maharashtra	महाराष्ट्र	Maharashtra	महाराष्ट्र	16.0779	75.8132	15620
13353632	Kambe	Kambe	Thane	Thane	Maharashtra	महाराष्ट्र	19.3124	73.0364	6642
1268205	Kamthi	Kamthi	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.2161	79.1973	86793
1268153	Kandahar	Kandahar	Nanded	Nanded	Maharashtra	महाराष्ट्र	18.8731	77.1923	24843
11031613	Kandari	Kandari	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	21.0608	75.8098	16353
1268114	Kandri	Kandri	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.4203	79.2766	8315
10469713	Kandri	Kandri	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.2430	79.2391	10624
10469715	Kanhan	Kanhan	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.2290	79.2398	22945
1268035	Kankauli	Kankauli	Sindhudurg	Sindhudurg	Maharashtra	महाराष्ट्र	16.2661	73.7122	16398
1268020	Kannad	Kannad	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	20.2568	75.1379	42056
1267904	Karad	Karad	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.2894	74.1818	55663
1267853	Karanja	Karanja	Washim	Washim	Maharashtra	महाराष्ट्र	20.4827	77.4886	67907
13353671	Karivali	Karivali	Thane	Thane	Maharashtra	महाराष्ट्र	19.2917	73.0382	12907
1267742	Karjat	कर्जत	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.9107	73.3235	34554
1267716	Karmala	Karmala	Solapur	Solapur	Maharashtra	महाराष्ट्र	18.4077	75.1939	23199
1267617	Kasara	Kasara	Thane	Thane	Maharashtra	महाराष्ट्र	19.6451	73.4743	15611
10699494	Katangi	Katangi	Gondiya	Gondiya	Maharashtra	महाराष्ट्र	21.4848	80.2035	6440
1267481	Kati	Kati	Osmanabad	Osmanabad	Maharashtra	महाराष्ट्र	17.9614	75.8889	12022
1267461	Katol	Katol	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.2739	78.5858	43267
11189057	Kegaon	Kegaon	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.8957	72.9131	7485
13353672	Khadkale	Khadkale	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.7614	73.5576	13435
1267195	Khadki	Khadki	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.5635	73.8521	75654
10503885	Khadki Buzurg	Khadki Buzurg	Akola	Akola	Maharashtra	महाराष्ट्र	20.6676	77.0223	12133
13353687	Khaira	Khaira	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.7867	72.7616	31699
10699503	Khamari	Khamari	Gondiya	Gondiya	Maharashtra	महाराष्ट्र	21.4268	80.2345	6794
1267084	Khamgaon	Khamgaon	Buldhana	Buldhana	Maharashtra	महाराष्ट्र	20.7074	76.5683	94604
10578714	Khandbara	Khandbara	Nandurbar	Nandurbar	Maharashtra	महाराष्ट्र	21.3061	74.0441	6511
1267006	Khapa	Khapa	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.4224	78.9817	15175
13353644	Khapar	Khapar	Nandurbar	Nandurbar	Maharashtra	महाराष्ट्र	21.5330	73.9312	7235
1266966	Kharakvasla	Kharakvasla	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.4400	73.7755	78684
13353631	Kharbav	Kharbav	Thane	Thane	Maharashtra	महाराष्ट्र	19.2970	72.9963	5250
1266943	Khardi	Khardi	Thane	Thane	Maharashtra	महाराष्ट्र	19.5876	73.3820	5579
8133395	Kharghar	खारघर	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	19.0498	73.0702	80612
1266813	Khed	Khed	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.3381	73.8468	7370
1266814	Khed	Khed	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	17.7189	73.3969	16892
13353668	Kherdi	Kherdi	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	17.5189	73.5566	12397
1266746	Khetia	खेतिया	Maharashtra	महाराष्ट्र	Maharashtra	महाराष्ट्र	21.6712	74.5854	15744
8468820	Khoni	खोणी	Thane	Thane	Maharashtra	महाराष्ट्र	19.3173	73.0597	26016
1266666	Khopoli	खोपोली	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.7856	73.3459	71141
1266631	Khuldabad	Khuldabad	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	20.0067	75.1924	15749
1266518	Kinwat	किनवट	Nanded	Nanded	Maharashtra	महाराष्ट्र	19.6256	78.1987	28454
1266390	Kodoli	Kodoli	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.8764	74.1909	17537
13353683	Kodoli	Kodoli	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.6702	74.0347	26106""",
        """1266285	Kolhapur	Kolhapur	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.6956	74.2317	549236
13353647	Kolki	Kolki	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.9792	74.4500	8054
1266210	Kondalwadi	Kondalwadi	Nanded	Nanded	Maharashtra	महाराष्ट्र	18.8073	77.7703	14770
10519947	Kondhi	Kondhi	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	20.0145	79.2856	10497
1266162	Kopargaon	कोपरगाँव	Ahmadnagar	Ahmadnagar	Maharashtra	महाराष्ट्र	19.8824	74.4761	65273
1266141	Koradi	Koradi	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.2476	79.1058	6321
1266116	Koregaon	Koregaon	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.6457	74.0591	25846
1266117	Koregaon	Koregaon	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.6991	74.1625	24690
13353679	Korochi	Korochi	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.7192	74.4451	20420
1265881	Koynanagar	कोयनानगर	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.4000	73.7667	28091
1265809	Kudal	Kudal	Sindhudurg	Sindhudurg	Maharashtra	महाराष्ट्र	16.0115	73.6887	16015
13353642	Kudus	Kudus	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.5336	73.1010	7204
10699493	Kudwa	Kudwa	Gondiya	Gondiya	Maharashtra	महाराष्ट्र	21.4780	80.1856	11549
1265539	Kurandvad	Kurandvad	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.6832	74.5889	22372
1265521	Kurduvadi	Kurduvadi	Solapur	Solapur	Maharashtra	महाराष्ट्र	18.0934	75.4157	23131
1265501	Kurkhera	Kurkhera	Gadchiroli	Gadchiroli	Maharashtra	महाराष्ट्र	20.6181	80.2085	7430
13353638	Kuwarbav	Kuwarbav	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	16.9945	73.3559	6497
1265085	Lanja	Lanja	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	16.8609	73.5499	14377
1265041	Lasalgaon	Lasalgaon	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	20.1427	74.2395	17360
1265014	Latur	लातूर	Latur	Latur	Maharashtra	महाराष्ट्र	18.3972	76.5678	382940
1264987	Loha	Loha	Nanded	Nanded	Maharashtra	महाराष्ट्र	18.9448	77.1155	24125
1264845	Lohara	Lohara	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	20.3898	78.0903	22664
1264816	Lohogaon	Lohogaon	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.5992	73.9270	13529
1264795	Lonand	Lonand	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	18.0404	74.1872	18723
1264794	Lonar	लोणार	Buldhana	Buldhana	Maharashtra	महाराष्ट्र	19.9853	76.5205	23416
1264793	Lonavla	Lonavla	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.7527	73.4057	58562
13645567	Maan	Maan	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.5812	73.7041	7527
1264491	Mahabaleshwar	Mahabaleshwar	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	17.5600	73.4000	13598
12501201	Mahabaleshwar	Mahabaleshwar	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.9232	73.6586	13393
1264489	Mahad	Mahad	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.0833	73.4167	27536
10469681	Mahadula	Mahadula	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.2526	79.0811	21481
13353633	Mahapoli	Mahapoli	Thane	Thane	Maharashtra	महाराष्ट्र	19.4056	73.0863	5666
10704206	Mahindale	Mahindale	Dhule	Dhule	Maharashtra	महाराष्ट्र	20.9054	74.7475	7977
1264297	Maindargi	Maindargi	Solapur	Solapur	Maharashtra	महाराष्ट्र	17.4574	76.2932	12363
1263684	Majalgaon	Majalgaon	Bid	Bid	Maharashtra	महाराष्ट्र	19.1551	76.2099	49453
1264217	Makhjan	Makhjan	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	17.2698	73.5003	10000
10688584	Maldhe	Maldhe	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	20.5216	74.5534	11881
1264115	Malegaon	Malegaon	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	20.5497	74.5346	481228
1264071	Malkapur	Malkapur	Buldhana	Buldhana	Maharashtra	महाराष्ट्र	20.8855	76.1993	67740
1264074	Malkapur	Malkapur	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.9200	73.9347	13343
11185528	Malkapur	Malkapur	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.2621	74.1757	32000
1264007	Malvan	Malvan	Sindhudurg	Sindhudurg	Maharashtra	महाराष्ट्र	16.0598	73.4629	18858
1263937	Manchar	Manchar	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	19.0044	73.9435	18876
1263932	Manda	Manda	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.5684	72.7972	7605
1263777	Mangalvedha	Mangalvedha	Solapur	Solapur	Maharashtra	महाराष्ट्र	17.5105	75.4471	21824
1263744	Mangrul Pir	Mangrul Pir	Washim	Washim	Maharashtra	महाराष्ट्र	20.3138	77.3418	30983
1263740	Mangvadi	Mangvadi	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.4313	73.8600	7685
1263664	Manmad	Manmad	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	20.2533	74.4376	80058
1263646	Manor	Manor	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.7244	72.9097	10421
1263621	Mansar	Mansar	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.3960	79.2635	6901
1263591	Manwath	मन्वथ	Parbhani	Parbhani	Maharashtra	महाराष्ट्र	19.3013	76.4973	32488
1263370	Matheran	Matheran	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.9828	73.2652	5287
1263294	Mauda	Mauda	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.1457	79.3979	14606
12501197	Maval	Maval	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.7553	73.4443	15612
13353669	Medankarwadi	Medankarwadi	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.7477	73.8691	12576
1263195	Mehkar	मेहकर	Buldhana	Buldhana	Maharashtra	महाराष्ट्र	20.1505	76.5684	45248
13353685	Mharal Bk	Mharal Bk	Thane	Thane	Maharashtra	महाराष्ट्र	19.2459	73.1771	29462
10453814	Mhasal	Mhasal	Wardha	Wardha	Maharashtra	महाराष्ट्र	20.7504	78.6363	8883
1263087	Mhasla	म्हसला	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.1334	73.1116	9679
1263083	Mhaswad	म्हसवड	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.6336	74.7877	24120
1262873	Mohpa	मोहपा	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.3101	78.8297	7140
13353659	Mohpada	Mohpada	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.8995	73.1822	9694
1262794	Moram	Moram	Osmanabad	Osmanabad	Maharashtra	महाराष्ट्र	17.7881	76.4708	18371
13353643	Morewadi	Morewadi	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.6624	74.2544	7222
1262740	Morsi	Morsi	Amravati Division	Amravati Division	Maharashtra	महाराष्ट्र	21.3403	78.0126	37333
1262689	Mowad	Mowad	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.4647	78.4510	9045
1262651	Mudkhed	Mudkhed	Nanded	Nanded	Maharashtra	महाराष्ट्र	19.1566	77.5030	23517
1262591	Mukher	Mukher	Nanded	Nanded	Maharashtra	महाराष्ट्र	18.7064	77.3679	28647
1262574	Mul	Mul	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	20.0699	79.6783	25449
1275339	Mumbai	ग्रेटर मुम्बई	Maharashtra	महाराष्ट्र	Maharashtra	महाराष्ट्र	19.0728	72.8826	12691836
1262444	Murbad	Murbad	Thane	Thane	Maharashtra	महाराष्ट्र	19.2539	73.3899	18725
1262435	Murgud	Murgud	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.3960	74.1914	11194
10515503	Murmari	Murmari	Bhandara	Bhandara	Maharashtra	महाराष्ट्र	21.0729	79.8280	7576
1262410	Murtajapur	Murtajapur	Akola	Akola	Maharashtra	महाराष्ट्र	20.7330	77.3669	40295
1262403	Murud	Murud	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.3282	72.9621	12665
13353664	Nachane	Nachane	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	16.9844	73.3393	11688
13353665	Nagapur	Nagapur	Ahmadnagar	Ahmadnagar	Maharashtra	महाराष्ट्र	19.1585	74.7009	11790
1262183	Nagothana	Nagothana	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.5422	73.1349	12549
1262180	Nagpur	नागपुर	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.1463	79.0849	2405665
1262073	Naldurg	Naldurg	Osmanabad	Osmanabad	Maharashtra	महाराष्ट्र	17.8167	76.2818	18341
10453733	Nalvadi	Nalvadi	Wardha	Wardha	Maharashtra	महाराष्ट्र	20.7574	78.6222	12119
10967957	Nanda	Nanda	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	19.7722	79.1309	9378
1261977	Nanded	नांदेड	Nanded	Nanded	Maharashtra	महाराष्ट्र	19.1602	77.3150	550564
1261971	Nandgaon	Nandgaon	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	20.3068	74.6550	24209
1261932	Nandura	Nandura	Buldhana	Buldhana	Maharashtra	महाराष्ट्र	20.8342	76.4592	44419
1261931	Nandurbar	नंदुरबार	Nandurbar	Nandurbar	Maharashtra	महाराष्ट्र	21.3667	74.2405	111037
1463377	Naoghar	Naoghar	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.8917	72.9857	6603
1261782	Narkher	Narkher	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.4723	78.5341	21127
10469865	Narsala	Narsala	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.0897	79.1359	17330
1261731	Nashik	नाशिक	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	19.9973	73.7910	1486053
1261714	Nateputa	Nateputa	Solapur	Solapur	Maharashtra	महाराष्ट्र	17.8989	74.7522	17930
1261664	Navapur	Navapur	Nandurbar	Nandurbar	Maharashtra	महाराष्ट्र	21.1616	73.7940	34207
10967892	Navkawada	Navkawada	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	19.9199	79.1077	5634
1261515	Ner	Ner	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	20.4897	77.8663	29302
1261512	Neral	Neral	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	19.0248	73.3169	18429
1261396	Nilanga	निलंगा	Latur	Latur	Maharashtra	महाराष्ट्र	18.1167	76.7528	36172
10214289	Nildoh	Nildoh	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.1107	78.9891	38157
11031631	Nimbhora Budrukh	Nimbhora Budrukh	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	21.0486	75.8419	7501
1261309	Nipani	Nipani	Maharashtra	महाराष्ट्र	Maharashtra	महाराष्ट्र	16.3990	74.3829	62865
1261250	Nizampur	Nizampur	Dhule	Dhule	Maharashtra	महाराष्ट्र	21.1128	74.3307	7696
1261068	Ozar	ओझर	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	20.0947	73.9282	51297
13353681	Pachgaon	Pachgaon	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.6602	74.2274	22353
1260959	Pachora	Pachora	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	20.6673	75.3530	59609
1260931	Padghe	Padghe	Thane	Thane	Maharashtra	महाराष्ट्र	19.3669	73.1758	6633
10873279	Padoli	Padoli	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	19.9997	79.2623	5275
1260833	Paithan	पैठण	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	19.4751	75.3856	41536
1260807	Pal	Pal	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	21.3618	75.9013	7041
1260730	Palghar	Palghar	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.6969	72.7654	72335
1260722	Pali	Pali	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.5380	73.2222	9176
13353656	Palidevad	Palidevad	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	19.0006	73.1338	9194
1260577	Panchgani	Panchgani	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.9245	73.8008	14894
1260547	Pandharkawada	Pandharkawada	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	20.0211	78.5463	31094
1260546	Pandharpur	पंढरपुर	Solapur	Solapur	Maharashtra	महाराष्ट्र	17.6792	75.3310	98923
1260434	Panvel	पनवेल	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.9888	73.1101	195373
11184592	Paranda	Paranda	Osmanabad	Osmanabad	Maharashtra	महाराष्ट्र	18.2632	75.4632	18758
1260341	Parbhani	परभणी	Parbhani	Parbhani	Maharashtra	महाराष्ट्र	19.2686	76.7708	307170
1260290	Parli Vaijnath	परली वैजनाथ	Bid	Bid	Maharashtra	महाराष्ट्र	18.8506	76.5316	94863
1260274	Parola	पारोला	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	20.8810	75.1194	37666
1260228	Partur	Partur	Jalna	Jalna	Maharashtra	महाराष्ट्र	19.5993	76.2154	35883
13353677	Pasthal	Pasthal	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.8202	72.7296	18194
1260177	Patan	Patan	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.3751	73.9014	13779
1260135	Pathardi	Pathardi	Ahmadnagar	Ahmadnagar	Maharashtra	महाराष्ट्र	19.1728	75.1743	27211
1260120	Pathri	Pathri	Parbhani	Parbhani	Maharashtra	महाराष्ट्र	19.2588	76.4341	37648
1260035	Patur	Patur	Akola	Akola	Maharashtra	महाराष्ट्र	20.4609	76.9373	21747
1260022	Pawni	Pawni	Bhandara	Bhandara	Maharashtra	महाराष्ट्र	20.7923	79.6364	23450
1259931	Pen	Pen	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.7373	73.0960	37852
1259811	Phaltan	फलटण	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.9911	74.4318	53202
10214666	Pimpalgaon	Pimpalgaon	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	20.4128	78.1282	8317
10688880	Pimpalgaon	Pimpalgaon	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	20.1452	74.2408	5741
1259652	Pimpri	पिंपरी	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.6229	73.8070	1284606
7626690	Pimpri-Chinchwad	पिंपरी चिंचवड	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.6187	73.8037	1727692
1259552	Pipri	Pipri	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	19.7937	75.5352	23047
10453729	Pipri	Pipri	Wardha	Wardha	Maharashtra	महाराष्ट्र	20.7861	78.5936	23661
1259542	Pirangut	Pirangut	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.5084	73.6892	14174
12501202	Poladpur	Poladpur	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	17.9842	73.4644	5944
6324621	Powai	पंचकुटिर	Mumbai Suburban	Mumbai Suburban	Maharashtra	महाराष्ट्र	19.1164	72.9047	20000
1259272	Pulgaon	Pulgaon	Wardha	Wardha	Maharashtra	महाराष्ट्र	20.7220	78.3206	35238
1259229	Pune	पुणे	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.5196	73.8554	3124458
1259177	Purna	Purna	Parbhani	Parbhani	Maharashtra	महाराष्ट्र	19.1817	77.0257	36433
13353640	Purne	Purne	Thane	Thane	Maharashtra	महाराष्ट्र	19.2586	73.0269	6588
1259154	Pusad	Pusad	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	19.9127	77.5784	73046
13353660	Rahanal	Rahanal	Thane	Thane	Maharashtra	महाराष्ट्र	19.2704	73.0272	10928
1259036	Rahata	Rahata	Ahmadnagar	Ahmadnagar	Maharashtra	महाराष्ट्र	19.7166	74.4811	22335
1259026	Rahimatpur	रहिमतपुर	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.5921	74.1997	17633
1259019	Rahuri	Rahuri	Ahmadnagar	Ahmadnagar	Maharashtra	महाराष्ट्र	19.3907	74.6498	38813
1258914	Rajapur	Rajapur	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	16.6568	73.5170	10718
1258859	Rajgurunagar	Rajgurunagar	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.8667	73.9000	25146
1258788	Rajur	Rajur	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	20.1109	78.8931	11934
1258786	Rajura	Rajura	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	19.7795	79.3646	29668
1258553	Ramtek	Ramtek	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.3956	79.3273	23404""",
        """13353689	Ranjangaon S	Ranjangaon S	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	19.8440	75.2148	42877
1258338	Ratnagiri	रत्नगिरी	Ratnagiri	Ratnagiri	Maharashtra	महाराष्ट्र	16.9915	73.3102	76229
1258307	Raver	Raver	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	21.2476	76.0351	27039
13353651	Rees	Rees	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.8954	73.2000	8632
1258190	Revadanda	Revadanda	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.5536	72.9256	10416
10700310	Risama	Risama	Gondiya	Gondiya	Maharashtra	महाराष्ट्र	21.3645	80.3711	6925
1258124	Risod	Risod	Washim	Washim	Maharashtra	महाराष्ट्र	19.9767	76.7880	34136
1258099	Roha	रोहे	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.4369	73.1196	90000
1271898	Sakharkherda	साखरखेर्डा	Buldhana	Buldhana	Maharashtra	महाराष्ट्र	20.2056	76.3976	14719
1257691	Sakoli	Sakoli	Bhandara	Bhandara	Maharashtra	महाराष्ट्र	21.0871	79.9915	14636
1257682	Sakri	साक्री	Dhule	Dhule	Maharashtra	महाराष्ट्र	20.9910	74.3148	21764
13353629	Samangaon	Samangaon	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	19.9683	73.8756	5156
11184449	Sanaswadi	Sanaswadi	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.6644	74.1094	13543
1257436	Sangamner	संगमनेर तालुक	Ahmadnagar	Ahmadnagar	Maharashtra	महाराष्ट्र	19.5678	74.2115	67309
1257416	Sangli	Sangli	Sangli	Sangli	Maharashtra	महाराष्ट्र	16.8544	74.5642	601214
10688582	Sangmeshwar	Sangmeshwar	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	20.5499	74.5283	10815
1257409	Sangola	Sangola	Solapur	Solapur	Maharashtra	महाराष्ट्र	17.4395	75.1938	34321
13353639	Sangramnagar	Sangramnagar	Solapur	Solapur	Maharashtra	महाराष्ट्र	17.8920	75.0062	6499
13353634	Sansari	Sansari	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	19.9058	73.8401	5780
1257307	Saoner	सावनेर	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.3851	78.9215	32498
10569337	Saori	Saori	Bhandara	Bhandara	Maharashtra	महाराष्ट्र	21.1120	79.5456	8770
1257215	Saravli	Saravli	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.7770	72.7528	10397
1257066	Sasvad	Sasvad	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.3435	74.0310	31821
1257060	Satana	Satana	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	20.5948	74.2030	37701
1257055	Satara	Satara	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.6859	73.9933	120195
1256968	Savantvadi	Savantvadi	Sindhudurg	Sindhudurg	Maharashtra	महाराष्ट्र	15.9041	73.8219	23851
1256959	Savda	Savda	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	21.1505	75.8894	20584
1257762	Selu	Selu	Parbhani	Parbhani	Maharashtra	महाराष्ट्र	19.4551	76.4407	46915
1256750	Shahada	Shahada	Nandurbar	Nandurbar	Maharashtra	महाराष्ट्र	21.5454	74.4711	61376
1256747	Shahapur	Shahapur	Thane	Thane	Maharashtra	महाराष्ट्र	19.4523	73.3257	11623
12501195	Shahuwadi	Shahuwadi	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.9099	73.9465	180322
1256620	Shegaon	शेगांव	Buldhana	Buldhana	Maharashtra	महाराष्ट्र	20.7932	76.6992	59672
13353674	Shelar	Shelar	Thane	Thane	Maharashtra	महाराष्ट्र	19.3222	73.0677	14899
1256846	Shendurjana	Shendurjana	Amravati Division	Amravati Division	Maharashtra	महाराष्ट्र	21.5249	78.2835	21748
1256489	Shirdi	शिरडी	Ahmadnagar	Ahmadnagar	Maharashtra	महाराष्ट्र	19.7662	74.4774	36004
1256486	Shirgaon	Shirgaon	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.6959	72.7153	5971
1256475	Shirpur	शिरपुर	Dhule	Dhule	Maharashtra	महाराष्ट्र	21.3482	74.8804	76905
1256470	Shirud	Shirud	Dhule	Dhule	Maharashtra	महाराष्ट्र	20.7353	74.8919	8455
1256469	Shirwal	Shirwal	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	18.1506	73.9779	12703
13353673	Shivaji Nagar	Shivaji Nagar	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	20.1265	79.0336	13877
13353661	Shivatkar	Shivatkar	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.1016	74.2142	11228
1256436	Sholapur	सोलापूर	Solapur	Solapur	Maharashtra	महाराष्ट्र	17.6715	75.9104	997281
1256426	Shrigonda	Shrigonda	Ahmadnagar	Ahmadnagar	Maharashtra	महाराष्ट्र	18.6153	74.6989	31134
11184435	Shrirampur	Shrirampur	Ahmadnagar	Ahmadnagar	Maharashtra	महाराष्ट्र	19.6220	74.6570	89282
12493784	Shrivardhan	Shrivardhan	Maharashtra	महाराष्ट्र	Maharashtra	महाराष्ट्र	18.0532	73.0011	15123
10469664	Silewara	Silewara	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.2912	79.1240	7290
1256269	Sillod	सिल्लोड	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	20.3030	75.6528	58230
1256206	Sindi	Sindi	Wardha	Wardha	Maharashtra	महाराष्ट्र	20.8051	78.8875	13636
10453829	Sindi	Sindi	Wardha	Wardha	Maharashtra	महाराष्ट्र	20.7424	78.5871	20956
1256205	Sindkhed Raja	Sindkhed Raja	Buldhana	Buldhana	Maharashtra	महाराष्ट्र	19.9536	76.1264	16434
1256119	Sinnar	सिन्नर	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	19.8451	73.9987	65299
1256065	Sironcha	Sironcha	Gadchiroli	Gadchiroli	Maharashtra	महाराष्ट्र	18.8483	79.9638	7427
1256025	Sirur	Sirur	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.8276	74.3748	37111
10641483	Sivar	Sivar	Akola	Akola	Maharashtra	महाराष्ट्र	20.6917	77.0510	6047
1255939	Sivni	Sivni	Akola	Akola	Maharashtra	महाराष्ट्र	20.6880	77.0489	13699
1255766	Sonegaon	Sonegaon	Wardha	Wardha	Maharashtra	महाराष्ट्र	20.6291	78.6921	12614
10214291	Sonegaon	Sonegaon	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.1367	78.9973	9387
1255764	Sonpet	Sonpet	Parbhani	Parbhani	Maharashtra	महाराष्ट्र	19.0259	76.4739	15765
1255716	Sopara	Sopara	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.4158	72.8008	184664
10688581	Soyagaon	Soyagaon	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	20.5525	74.5069	34341
1255667	Soygaon	Soygaon	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	20.5961	75.6176	23320
1255619	Srivardhan	Srivardhan	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.0459	73.0155	15279
1255496	Sultanpur	सुलतानपूर	Buldhana	Buldhana	Maharashtra	महाराष्ट्र	20.0870	76.5187	8688
1255348	Surgana	Surgana	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	20.5596	73.6375	6566
1255221	Takalghat	Takalghat	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	20.9152	78.9469	11363
10707464	Takli	Takli	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	20.4707	75.0244	10630
1255134	Talegaon Dabhade	Talegaon Dabhade	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.7350	73.6756	56435
1255109	Talni	तळणी	Jalna	Jalna	Maharashtra	महाराष्ट्र	19.8818	76.4732	5743
1255104	Taloda	Taloda	Nandurbar	Nandurbar	Maharashtra	महाराष्ट्र	21.5613	74.2124	26363
1255100	Taloje	Taloje	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	19.0856	73.0984	14318
13353630	Tamgaon	Tamgaon	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.6484	74.2991	5223
1254900	Tarapur	Tarapur	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.8650	72.6843	7493
1254858	Tasgaon	Tasgaon	Sangli	Sangli	Maharashtra	महाराष्ट्र	17.0370	74.6017	37945
1254787	Telhara	Telhara	Akola	Akola	Maharashtra	महाराष्ट्र	21.0269	76.8389	21146
1254661	Thane	ठाणे	Thane	Thane	Maharashtra	महाराष्ट्र	19.1970	72.9635	1841488
10469672	Tikadi	Tikadi	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.2577	79.2261	13741
10571120	Tirora	Tirora	Gondiya	Gondiya	Maharashtra	महाराष्ट्र	21.4041	79.9262	25181
1254177	Trimbak	Trimbak	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	19.9327	73.5291	12056
1254111	Tuljapur	Tuljapur	Osmanabad	Osmanabad	Maharashtra	महाराष्ट्र	18.0080	76.0701	35596
1254080	Tumsar	तुमसर	Bhandara	Bhandara	Maharashtra	महाराष्ट्र	21.3833	79.7333	44869
1253958	Udgir	Udgir	Latur	Latur	Maharashtra	महाराष्ट्र	18.3926	77.1176	103550
13353654	Ujalaiwadi	Ujalaiwadi	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.6654	74.2711	9075
1253894	Ulhasnagar	उल्हासनगर	Thane	Thane	Maharashtra	महाराष्ट्र	19.2167	73.1500	516584
1253870	Umarga	उमरगा	Osmanabad	Osmanabad	Maharashtra	महाराष्ट्र	17.8384	76.6233	35477
1253861	Umarkhed	Umarkhed	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	19.6014	77.6888	47458
10214682	Umarsera	Umarsera	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	20.3714	78.1234	21752
10503881	Umbri	Umbri	Akola	Akola	Maharashtra	महाराष्ट्र	20.7137	77.0264	20262
1253807	Umred	उमरेड	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	20.8540	79.3247	53971
1253804	Umri	Umri	Nanded	Nanded	Maharashtra	महाराष्ट्र	19.0391	77.6454	13501
1253774	Unchagao	Unchagao	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.6975	74.2733	31238
1253702	Uran	उरण	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.8781	72.9392	30439
1253676	Urun-Islampur	Urun-Islampur	Sangli	Sangli	Maharashtra	महाराष्ट्र	17.0500	74.2667	67391
13353662	Utekhol	Utekhol	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.2439	73.2867	11380
1253610	Vada	Vada	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.6535	73.1481	16750
13353645	Vadghar	Vadghar	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.9834	73.1040	7341
10214670	Vaghapur	Vaghapur	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	20.3954	78.1106	12684
1253557	Vagholi	Vagholi	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.5823	73.9830	33479
1253545	Vaijapur	Vaijapur	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	19.9267	74.7275	41296
11186259	Vangani	Vangani	Thane	Thane	Maharashtra	महाराष्ट्र	19.0924	73.2971	12628
1253403	Varangaon	Varangaon	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	21.0177	75.9104	44067
10688240	Varphalia	Varphalia	Nandurbar	Nandurbar	Maharashtra	महाराष्ट्र	21.8277	74.2191	6093
1253383	Varsoli	Varsoli	Raigarh	Raigarh	Maharashtra	महाराष्ट्र	18.6665	72.8692	11039
1253363	Vasind	Vasind	Thane	Thane	Maharashtra	महाराष्ट्र	19.4084	73.2629	20561
1253257	Vengurla	वेंगुर्ल	Sindhudurg	Sindhudurg	Maharashtra	महाराष्ट्र	15.8613	73.6318	12498
12519535	Vikramgad	Vikramgad	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.7972	73.0948	5991
13353641	Vilholi	Vilholi	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	19.9233	73.7173	6798
1253133	Virar	Virar	Palghar	Palghar	Maharashtra	महाराष्ट्र	19.4559	72.8114	1222390
1253091	Vite	Vite	Sangli	Sangli	Maharashtra	महाराष्ट्र	17.2734	74.5379	48289
1253052	Wadgaon	Wadgaon	Pune Division	Pune Division	Maharashtra	महाराष्ट्र	18.7392	73.6394	14595
1253056	Wadgaon	Wadgaon	Kolhapur	Kolhapur	Maharashtra	महाराष्ट्र	16.8355	74.3134	25651
13353691	Wadgaon Kolhati	Wadgaon Kolhati	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	19.8431	75.2360	65620
10536511	Waghoda	Waghoda	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.3731	78.9349	7628
1253013	Wai	वाई	Satara Division	Satara Division	Maharashtra	महाराष्ट्र	17.9528	73.8906	36025
10448734	Wajegaon	Wajegaon	Nanded	Nanded	Maharashtra	महाराष्ट्र	19.1439	77.3457	9772
10469637	Walni	Walni	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.3231	79.0872	9393
1252980	Waluj Buzurg	Waluj Buzurg	Aurangabad	Aurangabad	Maharashtra	महाराष्ट्र	19.7963	75.2265	20220
13353686	Walwadi	Walwadi	Dhule	Dhule	Maharashtra	महाराष्ट्र	20.9209	74.7611	29636
10214288	Wanadongri	Wanadongri	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.0938	78.9727	37667
1252960	Wani	Wani	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	20.0551	78.9531	58840
1252942	Wardha	वर्धा	Wardha	Wardha	Maharashtra	महाराष्ट्र	20.7393	78.5978	113759
10214278	Wardhamna	Wardhamna	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.1270	78.9503	6148
10469921	Wari	Wari	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.1531	79.0076	54048
1252925	Warora	वरोडा	Chandrapur	Chandrapur	Maharashtra	महाराष्ट्र	20.2289	79.0028	46532
1252919	Warud	वरुड	Amravati Division	Amravati Division	Maharashtra	महाराष्ट्र	21.4710	78.2696	47817
1252908	Washim	Washim	Washim	Washim	Maharashtra	महाराष्ट्र	20.1113	77.1330	78387
10568235	Worthi	Worthi	Bhandara	Bhandara	Maharashtra	महाराष्ट्र	21.2401	79.6442	13058
1252773	Yaval	Yaval	Jalgaon	Jalgaon	Maharashtra	महाराष्ट्र	21.1677	75.6976	36706
1252770	Yavatmal	Yavatmal	Yavatmal	Yavatmal	Maharashtra	महाराष्ट्र	20.3932	78.1320	128175
1252738	Yeola	येभ्ल	Nashik Division	Nashik Division	Maharashtra	महाराष्ट्र	20.0424	74.4894	49826
10469721	Yerkhera	Yerkhera	Nagpur Division	Nagpur Division	Maharashtra	महाराष्ट्र	21.2165	79.1855	15727
13494536	Andro	Andro	Imphal East	Imphal East	Manipur	Manipur	24.7485	94.0430	8744
8740324	Bishnupur	Bishnupur	Bishnupur	Bishnupur	Manipur	Manipur	24.6285	93.7618	12167
1273909	Churachandpur	Churachandpur	Churachandpur	Churachandpur	Manipur	Manipur	24.3335	93.6700	47774
13494533	Heingang	Heingang	Imphal East	Imphal East	Manipur	Manipur	24.8568	93.9468	6115
1269771	Imphal	इंफाल	Imphal East	Imphal East	Manipur	Manipur	24.8081	93.9442	277196
11875582	Jiribam	Jiribam	Jiribam	Jiribam	Manipur	Manipur	24.8043	93.1215	7343
1268567	Kakching	Kakching	Kakching	Kakching	Manipur	Manipur	24.4982	93.9813	32138
8432244	Kakching Khunou	ककचिंग खुनोउ	Kakching	Kakching	Manipur	Manipur	24.4047	93.8998	11379
1268086	Kangpokpi	Kangpokpi	Kangpokpi	Kangpokpi	Manipur	Manipur	25.1527	93.9717	7476
12523370	Keirao Bitra	Keirao Bitra	Thoubal	Thoubal	Manipur	Manipur	24.7111	93.9746	24900
13494531	Kiyamgei	Kiyamgei	Imphal East	Imphal East	Manipur	Manipur	24.7447	93.9382	5336
8432241	Kumbi	Kumbi	Bishnupur	Bishnupur	Manipur	Manipur	24.4328	93.8129	9546
13494535	Kwakta	Kwakta	Bishnupur	Bishnupur	Manipur	Manipur	24.4482	93.7302	8579
12523401	Lamshang	Lamshang	Imphal West	Imphal West	Manipur	Manipur	24.8159	93.8742	10593
1263255	Mayang Imphal	Mayang Imphal	Imphal West	Imphal West	Manipur	Manipur	24.6100	93.8887	24239
1262863	Moirang	Moirang	Bishnupur	Bishnupur	Manipur	Manipur	24.4975	93.7779	19893
11072202	Moreh	Moreh	Tengnoupal	Tengnoupal	Manipur	Manipur	24.2508	94.3007	16847
9782490	Nambol	Nambol	Bishnupur	Bishnupur	Manipur	Manipur	24.6956	93.8197	22512
13494538	Ningthoukhong	Ningthoukhong	Bishnupur	Bishnupur	Manipur	Manipur	24.5717	93.7641	13078
8432239	Oinam	Oinam	Bishnupur	Bishnupur	Manipur	Manipur	24.6890	93.8129	7161""",
        """12523366	Patsoi	Patsoi	Imphal West	Imphal West	Manipur	Manipur	24.7860	93.8802	5451
1259784	Phek	फेक जिला	Manipur	Manipur	Manipur	Manipur	25.6667	94.5000	15118
13494539	Samurou	Samurou	Imphal West	Imphal West	Manipur	Manipur	24.7009	93.9033	16582
8432237	Sengmai	Sengmai	Imphal West	Imphal West	Manipur	Manipur	24.9456	93.8814	5065
1256420	Shuganu	Shuganu	Kakching	Kakching	Manipur	Manipur	24.2955	93.8737	5132
13494534	Sikhong Sekmai	Sikhong Sekmai	Thoubal	Thoubal	Manipur	Manipur	24.6380	94.0934	7390
1255056	Tamenglong	Tamenglong	Tamenglong	Tamenglong	Manipur	Manipur	25.0164	93.4855	19363
13494537	Thongju	Thongju	Imphal West	Imphal West	Manipur	Manipur	24.7576	93.9374	10836
1254570	Thoubal	Thoubal	Thoubal	Thoubal	Manipur	Manipur	24.6388	93.9964	45947
13494532	Torban	Torban	Imphal East	Imphal East	Manipur	Manipur	24.7676	93.9469	5459
1253904	Ukhrul	उखरुल	Ukhrul	Ukhrul	Manipur	Manipur	25.1196	94.3642	27187
1252964	Wangjing	Wangjing	Thoubal	Thoubal	Manipur	Manipur	24.5892	94.0639	8055
12523388	Wangoi	Wangoi	Bishnupur	Bishnupur	Manipur	Manipur	24.6749	93.8999	14878
1252810	Yairipok	Yairipok	Thoubal	Thoubal	Manipur	Manipur	24.6779	94.0477	9569
1277903	Baghamara	Baghamara	South Garo Hills	South Garo Hills	Meghalaya	Meghalaya	25.1895	90.6479	13131
1274406	Cherrapunjee	चेरापुंजी	East Khasi Hills	East Khasi Hills	Meghalaya	Meghalaya	25.3009	91.6962	11722
1268810	Jowai	जवाई	West Jaintia Hills	West Jaintia Hills	Meghalaya	Meghalaya	25.4360	92.1913	28430
8740373	Laitumkhrah	Laitumkhrah	East Khasi Hills	East Khasi Hills	Meghalaya	Meghalaya	25.5707	91.8977	27219
1264285	Mairang	Mairang	Eastern West Khasi Hills	Eastern West Khasi Hills	Meghalaya	Meghalaya	25.5617	91.6360	14363
1263678	Mankachar	Mankachar	Meghalaya	Meghalaya	Meghalaya	Meghalaya	25.5335	89.8637	31091
12523250	Mawlai-Mawiong	Mawlai-Mawiong	East Khasi Hills	East Khasi Hills	Meghalaya	Meghalaya	25.6232	91.8817	55012
12523252	Mawpat	Mawpat	East Khasi Hills	East Khasi Hills	Meghalaya	Meghalaya	25.5990	91.9250	6184
1261208	Nongpoh	नॉँगपोह	Ri-Bhoi	Ri-Bhoi	Meghalaya	Meghalaya	25.9023	91.8769	17055
1261205	Nongstoin	नाँगस्टॉइन	West Khasi Hills	West Khasi Hills	Meghalaya	Meghalaya	25.5170	91.2648	28742
7701510	Nongthymmai	नोंगथिम्माई	East Khasi Hills	East Khasi Hills	Meghalaya	Meghalaya	25.5637	91.9064	38004
9408052	Nongumlong	Nongumlong	East Khasi Hills	East Khasi Hills	Meghalaya	Meghalaya	25.5644	91.8312	7381
11184460	Resubelpara	Resubelpara	North Garo Hills	North Garo Hills	Meghalaya	Meghalaya	25.9040	90.6075	19595
8430980	Shella	Shella	East Khasi Hills	East Khasi Hills	Meghalaya	Meghalaya	25.1786	91.6395	54039
1256523	Shillong	शिलाँग	East Khasi Hills	East Khasi Hills	Meghalaya	Meghalaya	25.5689	91.8831	143229
1254046	Tura	Tura	West Garo Hills	West Garo Hills	Meghalaya	Meghalaya	25.5142	90.2024	74858
1253791	Umsning	Umsning	Ri-Bhoi	Ri-Bhoi	Meghalaya	Meghalaya	25.7365	91.8880	8198
7701509	Williamnagar	Williamnagar	East Garo Hills	East Garo Hills	Meghalaya	Meghalaya	25.4955	90.6168	24597
1279186	Aizawl	आइज़ोल	Aizawl	Aizawl	Mizoram	Mizoram	23.7289	92.7179	293416
12523346	Hnahthial	Hnahthial	Hnahthial	Hnahthial	Mizoram	Mizoram	22.9661	92.9297	7187
8431474	Kawnpur	Kawnpur	Kolasib district	Kolasib district	Mizoram	Mizoram	24.0476	92.6756	7732
9072757	Khawzawl	खव्ज्वाल	Khawzawl	Khawzawl	Mizoram	Mizoram	23.5177	93.1889	11022
1266258	Kolasib	कोलसिब	Kolasib district	Kolasib district	Mizoram	Mizoram	24.2239	92.6787	25000
1264986	Lawngtlai	Lawngtlai	Lawngtlai	Lawngtlai	Mizoram	Mizoram	22.5325	92.8990	20830
1264688	Lunglei	लुंग्लेइ	Lunglei	Lunglei	Mizoram	Mizoram	22.8925	92.7422	57011
1263983	Mamit	Mamit	Mamit	Mamit	Mizoram	Mizoram	23.9270	92.4897	7884
1261468	Ngur	Ngur	Champhai	Champhai	Mizoram	Mizoram	23.5380	93.3732	32734
1257771	Saiha	Saiha	Saiha	Saiha	Mizoram	Mizoram	22.4918	92.9814	25110
1257743	Sairang	Sairang	Aizawl	Aizawl	Mizoram	Mizoram	23.8103	92.6523	5950
1257737	Saitlaw	Saitlaw	Mamit	Mamit	Mizoram	Mizoram	23.9719	92.5745	11043
12572558	Saitual	Saitual	Saitual	Saitual	Mizoram	Mizoram	23.6831	92.9671	11619
1256812	Serchhip	Serchhip	Serchhip	Serchhip	Mizoram	Mizoram	23.2931	92.8468	21158
1254609	Thenzawl	थेनज़ौल	Serchhip	Serchhip	Mizoram	Mizoram	23.3167	92.7500	7259
1274633	Chantongia	Chantongia	Mokokchung	Mokokchung	Nagaland	Nagaland	26.5459	94.6856	7532
12523443	Chumukedima	Chumukedima	Chumoukedima	Chumoukedima	Nagaland	Nagaland	25.8248	93.7759	25885
1272552	Dimapur	Dimapur	Dimapur	Dimapur	Nagaland	Nagaland	25.9117	93.7217	135860
13494541	Diphupar 'A'	Diphupar 'A'	Chumoukedima	Chumoukedima	Nagaland	Nagaland	25.8578	93.7690	10246
12523425	Jalukie	Jalukie	Peren	Peren	Nagaland	Nagaland	25.6467	93.6609	8706
1266366	Kohima	कोहिमा	Kohima	Kohima	Nagaland	Nagaland	25.6747	94.1110	99039
13494542	Kuda	Kuda	Chumoukedima	Chumoukedima	Nagaland	Nagaland	25.8909	93.7388	16108
1265267	Lakema	Lakema	Peren	Peren	Nagaland	Nagaland	25.5674	93.7606	5084
11184230	Longleng	Longleng	Longleng	Longleng	Nagaland	Nagaland	26.4899	94.8177	7613
12523444	Medziphema	Medziphema	Chumoukedima	Chumoukedima	Nagaland	Nagaland	25.7576	93.8654	8738
1262843	Mokokchung	Mokokchung	Mokokchung	Mokokchung	Nagaland	Nagaland	26.3248	94.5183	35913
1262824	Mon	Mon	Mon	Mon	Nagaland	Nagaland	26.7358	95.0584	26328
1262198	Naginimora	नागानीमोरा	Mon	Mon	Nagaland	Nagaland	26.8149	94.8108	8116
12523508	Pfutsero	Pfutsero	Phek	Phek	Nagaland	Nagaland	25.5704	94.2983	10371
1254148	Tseminyu	Tseminyu	Tseminyu	Tseminyu	Nagaland	Nagaland	25.9247	94.2161	6315
1254133	Tuensang	Tuensang	Tuensang District	Tuensang District	Nagaland	Nagaland	26.2670	94.8242	36774
11184234	Tuli	Tuli	Mokokchung	Mokokchung	Nagaland	Nagaland	26.6643	94.6421	7864
1252840	Wokha	Wokha	Wokha	Wokha	Nagaland	Nagaland	26.0972	94.2582	54010
1252653	Zunheboto	Zunheboto	Zunheboto	Zunheboto	Nagaland	Nagaland	25.9667	94.5167	29499
13494567	Agastinuagan	Agastinuagan	Ganjam	Ganjam	Odisha	Odisha	19.3700	85.0343	6411
1278681	Anandpur	Anandpur	Kendujhar	Kendujhar	Odisha	Odisha	21.2141	86.1249	39585
1278593	Angul	अंगुल	Angul District	Angul District	Odisha	Odisha	20.8409	85.1019	44386
13494570	Anjira	Anjira	Jajpur	Jajpur	Odisha	Odisha	20.8264	86.0335	6561
12518877	Arjyapalli Marine	Arjyapalli Marine	Ganjam	Ganjam	Odisha	Odisha	19.3167	84.9737	8001
1278279	Asika	Asika	Ganjam	Ganjam	Odisha	Odisha	19.6111	84.6600	21428
1278216	Athagarh	Athagarh	Cuttack	Cuttack	Odisha	Odisha	20.5200	85.6296	17304
1268610	Athmallik	अथ्मल्लिक	Angul District	Angul District	Odisha	Odisha	20.7212	84.5351	12298
1278026	Bada Barabil	Bada Barabil	Kendujhar	Kendujhar	Odisha	Odisha	22.1119	85.3868	56870
13494558	Badakodanda	Badakodanda	Ganjam	Ganjam	Odisha	Odisha	19.9374	84.5506	5137
1276970	Badamba	Badamba	Cuttack	Cuttack	Odisha	Odisha	20.4191	85.3446	6284
13494559	Badmal	Badmal	Balangir	Balangir	Odisha	Odisha	20.3805	83.2864	5431
1277658	Balagunda	Balagunda	Kendujhar	Kendujhar	Odisha	Odisha	22.1000	85.3667	11708
1277643	Balangir	Balangir	Balangir	Balangir	Odisha	Odisha	20.7042	83.4903	98238
1277599	Balasore	बालेश्वर	Baleshwar	Baleshwar	Odisha	Odisha	21.4927	86.9335	144373
1277576	Baliguda	बालिगुड़ा	Kandhamal	Kandhamal	Odisha	Odisha	20.1997	83.9094	16611
1277570	Balimila	Balimila	Malkangiri	Malkangiri	Odisha	Odisha	18.2517	82.1066	12008
13494572	Balipatapur	Balipatapur	Khordha	Khordha	Odisha	Odisha	19.9356	85.4968	6898
1277515	Balugan	Balugan	Puri	Puri	Odisha	Odisha	19.7333	85.2167	17645
1277514	Balugaon	Balugaon	Nayagarh District	Nayagarh District	Odisha	Odisha	20.1784	85.1133	17238
1277426	Banapur	Banapur	Khordha	Khordha	Odisha	Odisha	19.7789	85.1703	17499
10757563	Bandbahal	Bandbahal	Jharsuguda District	Jharsuguda District	Odisha	Odisha	21.7494	83.8776	9735
1277311	Bangomunda	Bangomunda	Balangir	Balangir	Odisha	Odisha	20.3430	82.9114	5759
1277273	Banki	Banki	Cuttack	Cuttack	Odisha	Odisha	20.3791	85.5295	17521
1277247	Banposh	Banposh	Sundargarh	Sundargarh	Odisha	Odisha	22.2483	84.8104	10430
7279597	Barbil	Barbil	Kendujhar	Kendujhar	Odisha	Odisha	22.1019	85.3775	66540
10756353	Bardol	Bardol	Baragarh	Baragarh	Odisha	Odisha	21.3819	83.5939	5441
1276988	Bargarh	बरगढ	Baragarh	Baragarh	Odisha	Odisha	21.3335	83.6191	80625
1276974	Barhagarh	Barhagarh	Ganjam	Ganjam	Odisha	Odisha	19.6450	84.4079	6982
1276942	Baripada	Baripada	Mayurbhanj	Mayurbhanj	Odisha	Odisha	21.9346	86.7285	116849
1276870	Barpali	Barpali	Baragarh	Baragarh	Odisha	Odisha	21.1900	83.5872	20850
1276731	Basudebpur	Basudebpur	Bhadrak	Bhadrak	Odisha	Odisha	21.1197	86.7290	33690
1276686	Baud	Baud	Baudh	Baudh	Odisha	Odisha	20.8377	84.3262	20424
13494560	Belagachhia	Belagachhia	Cuttack	Cuttack	Odisha	Odisha	20.4233	85.8523	5516
1276568	Belaguntha	Belaguntha	Ganjam	Ganjam	Odisha	Odisha	19.8825	84.6380	11297
10244604	Belpahar	Belpahar	Jharsuguda District	Jharsuguda District	Odisha	Odisha	21.8218	83.8458	38993
1276325	Bhadrak	भद्रक	Bhadrak	Bhadrak	Odisha	Odisha	21.0545	86.5156	121338
13494574	Bhakarsahi	Bhakarsahi	Khordha	Khordha	Odisha	Odisha	20.1855	86.0103	7110
1276159	Bhanjanagar	भंजनगर	Ganjam	Ganjam	Odisha	Odisha	19.9272	84.5820	20647
13494569	Bhapur	Bhapur	Khordha	Khordha	Odisha	Odisha	20.1742	86.0061	6438
1276023	Bhawanipatna	Bhawanipatna	Kalahandi	Kalahandi	Odisha	Odisha	19.9072	83.1670	69045
1275818	Bhuban	भुबन	Dhenkanal	Dhenkanal	Odisha	Odisha	20.8820	85.8333	22200
1275817	Bhubaneswar	भुवनेश्वर	Khordha	Khordha	Odisha	Odisha	20.2724	85.8338	885363
1275689	Bijepur	Bijepur	Baragarh	Baragarh	Odisha	Odisha	21.1893	83.4606	6922
1275558	Binika	बिनिका	Subarnapur	Subarnapur	Odisha	Odisha	21.0263	83.8120	15765
1275506	Birmitrapur	Birmitrapur	Sundargarh	Sundargarh	Odisha	Odisha	22.4000	84.7667	33442
1275443	Bissamcuttack	Bissamcuttack	Rayagada	Rayagada	Odisha	Odisha	19.5117	83.5060	8399
1275354	Bolanikhodan	Bolanikhodan	Kendujhar	Kendujhar	Odisha	Odisha	22.1131	85.3364	11942
1277344	Bonaigarh	Bonaigarh	Sundargarh	Sundargarh	Odisha	Odisha	21.8219	84.9520	7080
1275198	Brahmapur	ब्रह्मपुर	Ganjam	Ganjam	Odisha	Odisha	19.3115	84.7929	356598
1275194	Brajarajnagar	ब्रजराजनगर	Jharsuguda District	Jharsuguda District	Odisha	Odisha	21.8167	83.9167	80403
1275193	Bramhabarada	Bramhabarada	Jajpur	Jajpur	Odisha	Odisha	20.7426	86.2445	10721
13494564	Budhapanka	Budhapanka	Angul District	Angul District	Odisha	Odisha	20.8583	85.2420	6129
1275132	Buguda	Buguda	Ganjam	Ganjam	Odisha	Odisha	19.8081	84.7908	15176
1275050	Burla	Burla	Sambalpur	Sambalpur	Odisha	Odisha	21.5098	83.8726	46698
12522807	Byasanagar	Byasanagar	Jajpur	Jajpur	Odisha	Odisha	20.9557	86.1264	56946
1274822	Champua	Champua	Kendujhar	Kendujhar	Odisha	Odisha	22.0673	85.6646	10394
1274761	Chandbali	Chandbali	Bhadrak	Bhadrak	Odisha	Odisha	20.7752	86.7414	9918
10776734	Chandili	Chandili	Rayagada	Rayagada	Odisha	Odisha	19.2466	83.4058	18552
1274719	Chandpur	Chandpur	Nayagarh District	Nayagarh District	Odisha	Odisha	19.9431	85.4072	5565
1274533	Chhatrapur	छत्रपुर	Ganjam	Ganjam	Odisha	Odisha	19.3557	84.9836	22027
1274229	Chikiti	चिकिटी	Ganjam	Ganjam	Odisha	Odisha	19.2023	84.6145	11645
1274055	Chittarkonda	Chittarkonda	Malkangiri	Malkangiri	Odisha	Odisha	18.1253	82.1089	7260
10281812	Choudwar	Choudwar	Cuttack	Cuttack	Odisha	Odisha	20.5392	85.9151	52999
1273780	Cuttack	कटक	Cuttack	Cuttack	Odisha	Odisha	20.4650	85.8793	610189
13494557	Dadhapatna	Dadhapatna	Cuttack	Cuttack	Odisha	Odisha	20.4113	85.8270	5005
10778852	Damonojodi	Damonojodi	Koraput	Koraput	Odisha	Odisha	18.7632	82.9194	8862
1273469	Daringbarhi	Daringbarhi	Kandhamal	Kandhamal	Odisha	Odisha	19.9070	84.1241	6995
1273415	Daspalla	Daspalla	Nayagarh District	Nayagarh District	Odisha	Odisha	20.3396	84.8472	6906
1273246	Deogarh	Deogarh	Debagarh	Debagarh	Odisha	Odisha	21.5383	84.7334	22390
13494583	Dera Colliery Township	Dera Colliery Township	Angul District	Angul District	Odisha	Odisha	20.9528	85.1717	15787
9035005	Dhamanagar	Dhamanagar	Bhadrak	Bhadrak	Odisha	Odisha	20.9167	86.4500	22920
1272780	Dhenkanal	Dhenkanal	Dhenkanal	Dhenkanal	Odisha	Odisha	20.6574	85.5969	67414
1272634	Digapahandi	दिगपहंडी	Ganjam	Ganjam	Odisha	Odisha	19.3727	84.5718	13190
13494566	Dungamal	Dungamal	Khordha	Khordha	Odisha	Odisha	19.6803	85.1821	6271
13494576	Erei	Erei	Bhadrak	Bhadrak	Odisha	Odisha	21.0871	86.5270	7890
1271621	Ganjam	Ganjam	Ganjam	Ganjam	Odisha	Odisha	19.3870	85.0508	11747
13494582	Ghantapada	Ghantapada	Angul District	Angul District	Odisha	Odisha	20.9345	85.1879	15169
13494562	Godiputamatiapara	Godiputamatiapara	Puri	Puri	Odisha	Odisha	20.1392	85.7029	5967
1270961	Gopalpur	Gopalpur	Ganjam	Ganjam	Odisha	Odisha	19.2586	84.9052	7221
13494575	Gotamara	Gotamara	Angul District	Angul District	Odisha	Odisha	20.8583	85.2027	7420
1270818	Gudari	Gudari	Rayagada	Rayagada	Odisha	Odisha	19.3476	83.7813	6931
1270667	Gunupur	Gunupur	Rayagada	Rayagada	Odisha	Odisha	19.0804	83.8088	28870
1270066	Hinjilicut	हिंजिलिकट	Ganjam	Ganjam	Odisha	Odisha	19.4817	84.7449	24671""",
        """1270059	Hirakud	Hirakud	Sambalpur	Sambalpur	Odisha	Odisha	21.5250	83.8727	30207
1269657	Itamati	Itamati	Nayagarh District	Nayagarh District	Odisha	Odisha	20.1378	85.1524	10317
1269581	Jagatsinghapur	Jagatsinghapur	Jagatsinghpur	Jagatsinghpur	Odisha	Odisha	20.2557	86.1711	33631
11692058	Jajang	Jajang	Kendujhar	Kendujhar	Odisha	Odisha	21.9383	85.4425	7482
1269477	Jajpur	Jajpur	Jajpur	Jajpur	Odisha	Odisha	20.8485	86.3373	42157
11185500	Jalda	Jalda	Sundargarh	Sundargarh	Odisha	Odisha	22.1872	84.8436	15789
1269413	Jaleshwar	Jaleshwar	Baleshwar	Baleshwar	Odisha	Odisha	21.8018	87.2225	25747
1269154	Jatani	Jatani	Khordha	Khordha	Odisha	Odisha	20.1597	85.7074	63697
1269092	Jeypore	Jeypore	Koraput	Koraput	Odisha	Odisha	18.8563	82.5716	84830
1268977	Jharsuguda	झर्सुगुडा	Jharsuguda District	Jharsuguda District	Odisha	Odisha	21.8553	84.0070	97730
11692800	Jhompra	Jhompra	Kendujhar	Kendujhar	Odisha	Odisha	21.8255	85.5684	6064
9063948	Joda	Joda	Kendujhar	Kendujhar	Odisha	Odisha	22.0170	85.4220	46631
1269178	Joshipur	Joshipur	Mayurbhanj	Mayurbhanj	Odisha	Odisha	21.9627	86.0751	5101
1268418	Kaliapani	Kaliapani	Jajpur	Jajpur	Odisha	Odisha	21.0517	85.7772	5028
1268279	Kamakhyanagar	Kamakhyanagar	Dhenkanal	Dhenkanal	Odisha	Odisha	20.9338	85.5449	16810
13494571	Kandasar	Kandasar	Angul District	Angul District	Odisha	Odisha	20.8416	85.1425	6668
11719751	Kandragadia	Kandragadia	Jajpur	Jajpur	Odisha	Odisha	21.0072	85.7374	5505
11185522	Kansbahal	Kansbahal	Sundargarh	Sundargarh	Odisha	Odisha	22.2164	84.6635	9923
1267978	Kantabanji	Kantabanji	Balangir	Balangir	Odisha	Odisha	20.4671	82.9204	21819
1267964	Kantilo	Kantilo	Nayagarh District	Nayagarh District	Odisha	Odisha	20.3615	85.1921	9181
1267842	Karanjia	Karanjia	Mayurbhanj	Mayurbhanj	Odisha	Odisha	21.7626	85.9732	22865
12518860	Kasinagar	Kasinagar	Gajapati	Gajapati	Odisha	Odisha	18.8570	83.8809	9684
12518878	Kavisuryanagar	Kavisuryanagar	Ganjam	Ganjam	Odisha	Odisha	19.5815	84.7601	17430
1267283	Kendraparha	Kendraparha	Kendrapara	Kendrapara	Odisha	Odisha	20.5017	86.4223	47006
1267267	Keonjhargarh	Keonjhargarh	Kendujhar	Kendujhar	Odisha	Odisha	21.6318	85.5969	60590
1267222	Kesinga	Kesinga	Kalahandi	Kalahandi	Odisha	Odisha	20.1878	83.2195	19239
10756350	Khaliapali	Khaliapali	Baragarh	Baragarh	Odisha	Odisha	21.3640	83.6164	6865
1267112	Khallikot	Khallikot	Ganjam	Ganjam	Odisha	Odisha	19.6091	85.0861	13022
1267036	Khandpara	Khandpara	Nayagarh District	Nayagarh District	Odisha	Odisha	20.2644	85.1767	9038
1266924	Kharhial	Kharhial	Nuapada	Nuapada	Odisha	Odisha	20.2885	82.7606	15087
13494585	Khariar Road	Khariar Road	Nuapada	Nuapada	Odisha	Odisha	20.8987	82.5089	18967
12518850	Khatiguda	Khatiguda	Nabarangpur	Nabarangpur	Odisha	Odisha	19.2375	82.7881	6361
1266616	Khordha	खुर्दा	Khordha	Khordha	Odisha	Odisha	20.1827	85.6163	46205
1266503	Kiri Buru	Kiri Buru	Kendujhar	Kendujhar	Odisha	Odisha	22.0833	85.3500	9719
1266422	Kodala	Kodala	Ganjam	Ganjam	Odisha	Odisha	19.6242	84.9407	13965
1266348	Koira	Koira	Sundargarh	Sundargarh	Odisha	Odisha	21.9049	85.2421	6763
1266220	Konarka	Konarka	Puri	Puri	Odisha	Odisha	19.8902	86.0976	16834
1266128	Koraput	कोरापुट	Koraput	Koraput	Odisha	Odisha	18.8120	82.7105	47468
13494580	Krushnanandapur	Krushnanandapur	Jagatsinghpur	Jagatsinghpur	Odisha	Odisha	20.3587	86.2606	8974
1266433	Kuchinda	Kuchinda	Sambalpur	Sambalpur	Odisha	Odisha	21.7436	84.3485	15576
1265761	Kukkudakhandi	Kukkudakhandi	Ganjam	Ganjam	Odisha	Odisha	19.3936	84.7550	7361
1265721	Kullada	Kullada	Ganjam	Ganjam	Odisha	Odisha	19.9694	84.6329	5645
1265686	Kumarmunda	Kumarmunda	Sundargarh	Sundargarh	Odisha	Odisha	22.3000	84.7833	9043
10778854	Kurmur	Kurmur	Koraput	Koraput	Odisha	Odisha	18.7545	82.9379	8504
13494573	Lalsingi	Lalsingi	Ganjam	Ganjam	Odisha	Odisha	19.9474	84.5711	7078
12522825	Lathikata	Lathikata	Sundargarh	Sundargarh	Odisha	Odisha	22.1307	84.8901	7405
13494584	Lochapada	Lochapada	Ganjam	Ganjam	Odisha	Odisha	19.3287	84.8007	16377
1264718	Loisinga	लोईसिंहा	Balangir	Balangir	Odisha	Odisha	20.8667	83.5167	6220
13494561	Majhihara	Majhihara	Khordha	Khordha	Odisha	Odisha	20.1754	86.0001	5598
1264075	Malakanagiri	Malakanagiri	Malkangiri	Malkangiri	Odisha	Odisha	18.3643	81.8880	31007
1262926	Mohana	Mohana	Gajapati	Gajapati	Odisha	Odisha	19.4427	84.2613	5197
13494565	Mukhiguda	Mukhiguda	Kalahandi	Kalahandi	Odisha	Odisha	19.4402	82.8505	6155
12522811	Nalco	Nalco	Angul District	Angul District	Odisha	Odisha	20.8654	85.1828	19644
1261580	Nayagarh	Nayagarh	Nayagarh District	Nayagarh District	Odisha	Odisha	20.1288	85.0963	17030
1261402	Nilagiri	नीलगिरि	Baleshwar	Baleshwar	Odisha	Odisha	21.4624	86.7679	17264
1261375	Nimaparha	Nimaparha	Puri	Puri	Odisha	Odisha	20.0576	86.0044	19289
1261162	Nowrangapur	Nowrangapur	Nabarangpur	Nabarangpur	Odisha	Odisha	19.2311	82.5483	1220946
1261153	Nuahata	Nuahata	Angul District	Angul District	Odisha	Odisha	20.8359	85.2341	5920
13494578	Nuapatna	Nuapatna	Cuttack	Cuttack	Odisha	Odisha	20.4462	85.4690	8057
11184613	Odagaon	Odagaon	Nayagarh District	Nayagarh District	Odisha	Odisha	20.0162	84.9872	5401
1260940	Padampur	Padampur	Baragarh	Baragarh	Odisha	Odisha	20.9993	83.0632	16387
1260916	Padmapur	पद्मपुर	Baragarh	Baragarh	Odisha	Odisha	21.0000	83.0667	17625
1260696	Pal Lahara	Pal Lahara	Angul District	Angul District	Odisha	Odisha	21.4335	85.1918	5749
1260640	Paluru	Paluru	Ganjam	Ganjam	Odisha	Odisha	19.4667	85.1333	5019
1260393	Paradip Garh	Paradip Garh	Jagatsinghpur	Jagatsinghpur	Odisha	Odisha	20.3164	86.6085	85868
1260390	Paralakhemundi	पारलाखेमूंदी	Gajapati	Gajapati	Odisha	Odisha	18.7762	84.0950	87152
1260178	Patamundai	Patamundai	Kendrapara	Kendrapara	Odisha	Odisha	20.5781	86.5606	36528
13494563	Pathar	Pathar	Ganjam	Ganjam	Odisha	Odisha	19.6421	85.1674	6072
1260082	Patnagarh	Patnagarh	Balangir	Balangir	Odisha	Odisha	20.7083	83.1326	21024
1259756	Phulbani	Phulbani	Kandhamal	Kandhamal	Odisha	Odisha	20.4810	84.2306	37371
1259592	Pipili	पिपिली	Puri	Puri	Odisha	Odisha	20.1136	85.8315	17623
1259446	Polasara	पोलसरा	Ganjam	Ganjam	Odisha	Odisha	19.6939	84.8140	23119
13494581	Pratapsasan	Pratapsasan	Khordha	Khordha	Odisha	Odisha	20.2046	85.8717	12830
1259184	Puri	Puri	Puri	Puri	Odisha	Odisha	19.7982	85.8249	200564
1259158	Purushottampur	Purushottampur	Ganjam	Ganjam	Odisha	Odisha	19.5202	84.8851	15366
1265830	Rairangpur	राइरंगपुर	Mayurbhanj	Mayurbhanj	Odisha	Odisha	22.2667	86.1739	34929
1258904	Raja Ranapur	Raja Ranapur	Nayagarh District	Nayagarh District	Odisha	Odisha	20.0617	85.3436	10001
8741053	Rajgangpur	Rajgangpur	Sundargarh	Sundargarh	Odisha	Odisha	22.2000	84.5830	51362
1258714	Rambha	Rambha	Ganjam	Ganjam	Odisha	Odisha	19.5167	85.1000	12111
1258619	Rampur	Rampur	Sambalpur	Sambalpur	Odisha	Odisha	21.0735	84.3410	15379
1258620	Rampur	Rampur	Kalahandi	Kalahandi	Odisha	Odisha	20.1981	83.5205	7892
13308246	Raurkela Industrial Township	Raurkela Industrial Township	Sundargarh	Sundargarh	Odisha	Odisha	22.1999	84.8618	216410
1258289	Rayagada	Rayagada	Rayagada	Rayagada	Odisha	Odisha	19.1713	83.4143	71208
1258229	Remuna	रेमुना	Baleshwar	Baleshwar	Odisha	Odisha	21.5280	86.8716	33378
1258221	Rengali	Rengali	Sambalpur	Sambalpur	Odisha	Odisha	21.6460	84.0531	10867
11691505	Rengali	Rengali	Angul District	Angul District	Odisha	Odisha	21.2544	85.0330	6345
1258315	Rourkela	राउरकेला	Sundargarh	Sundargarh	Odisha	Odisha	22.2250	84.8641	273317
1257542	Sambalpur	संबलपुर	Sambalpur	Sambalpur	Odisha	Odisha	21.4653	83.9757	189366
13494568	Saranga	Saranga	Dhenkanal	Dhenkanal	Odisha	Odisha	20.9255	85.2640	6426
13494579	Sayadpur	Sayadpur	Jajpur	Jajpur	Odisha	Odisha	20.7279	86.4007	8798
9031033	Sheragada	Sheragada	Ganjam	Ganjam	Odisha	Odisha	19.5130	84.6041	6653
1255872	Sohela	Sohela	Baragarh	Baragarh	Odisha	Odisha	21.3015	83.3980	6917
1255763	Sonepur	सोनपुर	Subarnapur	Subarnapur	Odisha	Odisha	20.8333	83.9167	20770
1255712	Sorada	Sorada	Ganjam	Ganjam	Odisha	Odisha	19.7608	84.4300	15117
1255710	Sorala	Sorala	Ganjam	Ganjam	Odisha	Odisha	19.1308	84.7509	8258
1255705	Soro	Soro	Baleshwar	Baleshwar	Odisha	Odisha	21.2785	86.6883	32531
1255594	Subulia	Subulia	Subarnapur	Subarnapur	Odisha	Odisha	20.8959	84.1693	5072
8741024	Sunabeda	Sunabeda	Koraput	Koraput	Odisha	Odisha	18.7284	82.8293	50394
1255450	Sunakhala	Sunakhala	Nayagarh District	Nayagarh District	Odisha	Odisha	20.1668	85.3323	6299
1255437	Sundergarh	सुंदरगढ	Sundargarh	Sundargarh	Odisha	Odisha	22.1167	84.0333	45036
13494577	Suvani	Suvani	Ganjam	Ganjam	Odisha	Odisha	19.1334	84.7151	7993
1255143	Talcher	Talcher	Angul District	Angul District	Odisha	Odisha	20.9493	85.2335	40841
1254925	Tarabha	Tarabha	Subarnapur	Subarnapur	Odisha	Odisha	20.7325	83.6744	8334
8440767	Tikarapara	Tikarapara	Rayagada	Rayagada	Odisha	Odisha	19.6239	83.4954	8346
1254304	Titlagarh	Titlagarh	Balangir	Balangir	Odisha	Odisha	20.2896	83.1523	34067
1253979	Udala	उदला	Mayurbhanj	Mayurbhanj	Odisha	Odisha	21.5781	86.5668	13152
1253992	Udayagiri	Udayagiri	Kandhamal	Kandhamal	Odisha	Odisha	20.1242	84.3687	11302
11679729	Ariyankuppam	Ariyankuppam	Puducherry	Puducherry	Puducherry	Puducherry	11.8953	79.8071	29808
11679708	Gundupalaiyam	Gundupalaiyam	Puducherry	Puducherry	Puducherry	Puducherry	11.9410	79.8029	300104
1267887	Karaikal	Karaikal	Karaikal	Karaikal	Puducherry	Puducherry	10.9167	79.8333	86838
13494586	Kurumbapet	Kurumbapet	Puducherry	Puducherry	Puducherry	Puducherry	11.9398	79.7713	32871
11679731	Manaveli	Manaveli	Puducherry	Puducherry	Puducherry	Puducherry	11.8909	79.8104	15666
1259425	Puducherry	पॉण्डिचेरी	Puducherry	Puducherry	Puducherry	Puducherry	11.9338	79.8298	657209
11621236	Tirumalarajanpatnam	Tirumalarajanpatnam	Karaikal	Karaikal	Puducherry	Puducherry	10.8721	79.8302	11264
1253169	Villianur	विल्लियानूर	Puducherry	Puducherry	Puducherry	Puducherry	11.9139	79.7557	34383
1279403	Abohar	अबोहर	Fazilka	Fazilka	Punjab	पंजाब	30.1445	74.1955	145302
1462733	Adampur	अदम्पुर्	Jalandhar	Jalandhar	Punjab	पंजाब	31.4322	75.7148	20922
13494596	Ahmedgarh	Ahmedgarh	Malerkotla	Malerkotla	Punjab	पंजाब	30.6773	75.8263	31302
1279158	Ajnala	Ajnala	Amritsar	Amritsar	Punjab	पंजाब	31.8447	74.7630	21107
1279148	Akalgarh	Akalgarh	Sangrur	Sangrur	Punjab	पंजाब	29.8207	75.8908	6993
10256352	Akalgarh	Akalgarh	Ludhiana	Ludhiana	Punjab	पंजाब	30.7595	75.6457	7678
1279050	Alawalpur	Alawalpur	Jalandhar	Jalandhar	Punjab	पंजाब	31.4316	75.6561	7815
10432960	Amargarh	Amargarh	Malerkotla	Malerkotla	Punjab	पंजाब	30.4621	76.0144	7339
1278758	Amloh	अमलोह	Fatehgarh Sahib	Fatehgarh Sahib	Punjab	पंजाब	30.6084	76.2320	14696
1278710	Amritsar	अमृतसर	Amritsar	Amritsar	Punjab	पंजाब	31.6223	74.8753	1159227
1278676	Anandpur	Anandpur	Rupnagar	Rupnagar	Punjab	पंजाब	31.2393	76.5025	16282
10713706	Apra	Apra	Jalandhar	Jalandhar	Punjab	पंजाब	31.0863	75.8791	6258
1278077	Baba Bakala	Baba Bakala	Amritsar	Amritsar	Punjab	पंजाब	31.5555	75.2639	8946
10256415	Baddowal	Baddowal	Ludhiana	Ludhiana	Punjab	पंजाब	30.8611	75.7469	6825
1277992	Badhni Kalan	Badhni Kalan	Moga	Moga	Punjab	पंजाब	30.6813	75.2909	6786
1277902	Bagha Purana	Bagha Purana	Moga	Moga	Punjab	पंजाब	30.6881	75.0984	25206
10682086	Bahrampur	Bahrampur	Gurdaspur	Gurdaspur	Punjab	पंजाब	32.1315	75.3956	5432
1277666	Balachor	Balachor	Shahid Bhagat Singh Nagar	Shahid Bhagat Singh Nagar	Punjab	पंजाब	31.0606	76.3017	21631
10733995	Balaungi	Balaungi	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.7306	76.6937	15982
1277338	Banga	Banga	Shahid Bhagat Singh Nagar	Shahid Bhagat Singh Nagar	Punjab	पंजाब	31.1887	75.9950	20906
1277200	Banur	Banur	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.5541	76.7195	18775
13494595	Bareta	Bareta	Mansa	Mansa	Punjab	पंजाब	29.8635	75.6964	17432
1276895	Barnala	Barnala	Barnala	Barnala	Punjab	पंजाब	30.3745	75.5487	116449
10017352	Baruwali	Baruwali	Muktsar	Muktsar	Punjab	पंजाब	30.5378	74.6538	8668
1276764	Basi	Basi	Fatehgarh Sahib	Fatehgarh Sahib	Punjab	पंजाब	30.6885	76.4011	20288
1276765	Basi	Basi	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.5881	76.8450	26295
1276720	Batala	Batala	Gurdaspur	Gurdaspur	Punjab	पंजाब	31.8092	75.2029	158621
1276070	Bathinda	बठिंडा	Bathinda	Bathinda	Punjab	पंजाब	30.2075	74.9389	285788
1276616	Begowal	Begowal	Kapurthala	Kapurthala	Punjab	पंजाब	31.6115	75.5213	10175
10703579	Behjoga	Behjoga	Hoshiarpur	Hoshiarpur	Punjab	पंजाब	31.9385	75.8149	5722
1276353	Bhadaur	Bhadaur	Barnala	Barnala	Punjab	पंजाब	30.4765	75.3305	18561
1276315	Bhadson	Bhadson	Patiala	Patiala	Punjab	पंजाब	30.5067	76.2471	7260
7645174	Bhagta	Bhagta	Bathinda	Bathinda	Punjab	पंजाब	30.4757	75.0981	14467
10261640	Bhamian Kalan	Bhamian Kalan	Ludhiana	Ludhiana	Punjab	पंजाब	30.9191	75.9423	13174
6989990	Bhankarpur	Bhankarpur	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.6062	76.8363	10768""",
        """10261557	Bhattian	Bhattian	Ludhiana	Ludhiana	Punjab	पंजाब	30.9610	75.8289	11066
1276026	Bhawanigarh	Bhawanigarh	Sangrur	Sangrur	Punjab	पंजाब	30.2669	76.0385	22320
1275977	Bhikhi	Bhikhi	Mansa	Mansa	Punjab	पंजाब	30.0592	75.5350	17825
1275974	Bhikkiwind Uttar	Bhikkiwind Uttar	Tarn Taran	Tarn Taran	Punjab	पंजाब	31.3494	74.7027	20526
1275882	Bhogpur	Bhogpur	Jalandhar	Jalandhar	Punjab	पंजाब	31.5544	75.6427	18008
10252936	Bhucho Mandi	Bhucho Mandi	Bathinda	Bathinda	Punjab	पंजाब	30.2129	75.0969	14961
1275859	Bhulath Gharbi	Bhulath Gharbi	Kapurthala	Kapurthala	Punjab	पंजाब	31.5428	75.5075	10669
1275622	Bilga	Bilga	Jalandhar	Jalandhar	Punjab	पंजाब	31.0499	75.6544	10125
10436836	Boh	Boh	Punjab	पंजाब	Punjab	पंजाब	30.3809	76.8800	8482
10700999	Budha Theh	Budha Theh	Amritsar	Amritsar	Punjab	पंजाब	31.5177	75.3009	10979
1275147	Budhlada	Budhlada	Mansa	Mansa	Punjab	पंजाब	29.9280	75.5620	26172
1275096	Bungal	Bungal	Pathankot	Pathankot	Punjab	पंजाब	32.3139	75.7491	5257
1274840	Chamkor	Chamkor	Rupnagar	Rupnagar	Punjab	पंजाब	30.8975	76.4154	13920
1436610	Chima	Chima	Ludhiana	Ludhiana	Punjab	पंजाब	30.6854	76.0864	9894
1274184	Chiman	Chiman	Sangrur	Sangrur	Punjab	पंजाब	30.0936	75.6875	11615
1273944	Chuganwan	Chuganwan	Amritsar	Amritsar	Punjab	पंजाब	31.7057	74.6633	5416
10304277	Chuhal	Chuhal	Hoshiarpur	Hoshiarpur	Punjab	पंजाब	31.5950	75.9684	7304
6989964	Dappar	Dappar	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.5207	76.8161	5936
1273410	Dasuya	Dasuya	Hoshiarpur	Hoshiarpur	Punjab	पंजाब	31.8168	75.6531	25192
10684769	Daulatpur	Daulatpur	Pathankot	Pathankot	Punjab	पंजाब	32.2666	75.6326	12988
1273173	Dera Nanak	Dera Nanak	Gurdaspur	Gurdaspur	Punjab	पंजाब	32.0373	75.0279	7491
1272985	Dhanaula	Dhanaula	Barnala	Barnala	Punjab	पंजाब	30.2822	75.5734	19920
1272860	Dhariwal	Dhariwal	Gurdaspur	Gurdaspur	Punjab	पंजाब	31.9562	75.3239	20604
1272839	Dharmkot	Dharmkot	Moga	Moga	Punjab	पंजाब	30.9456	75.2324	19057
1272771	Dhilwan	धिल्वन	Kapurthala	Kapurthala	Punjab	पंजाब	31.5143	75.3457	8447
13494591	Dhin	Dhin	Jalandhar	Jalandhar	Punjab	पंजाब	31.2659	75.6092	5961
1272670	Dhuri	Dhuri	Sangrur	Sangrur	Punjab	पंजाब	30.3685	75.8679	55225
1272546	Dinanagar	Dinanagar	Gurdaspur	Gurdaspur	Punjab	पंजाब	32.1366	75.4729	23976
1272517	Dirba	Dirba	Sangrur	Sangrur	Punjab	पंजाब	30.0722	75.9961	16952
1272375	Doraha	Doraha	Ludhiana	Ludhiana	Punjab	पंजाब	30.7995	76.0236	25424
1271949	Faridkot	Faridkot	Faridkot	Faridkot	Punjab	पंजाब	30.6740	74.7558	87695
10700647	Fateh Nangal	Fateh Nangal	Gurdaspur	Gurdaspur	Punjab	पंजाब	31.9453	75.3191	7721
1271933	Fatehabad	Fatehabad	Tarn Taran	Tarn Taran	Punjab	पंजाब	31.3811	75.0996	8860
1271923	Fatehgarh Churian	Fatehgarh Churian	Gurdaspur	Gurdaspur	Punjab	पंजाब	31.8643	74.9566	18051
1271891	Fazilka	Fazilka	Fazilka	Fazilka	Punjab	पंजाब	30.4021	74.0284	76492
1271883	Firozpur	Firozpur	Firozpur	Firozpur	Punjab	पंजाब	30.9257	74.6131	110313
1271575	Garhdiwala	Garhdiwala	Hoshiarpur	Hoshiarpur	Punjab	पंजाब	31.7415	75.7557	7593
1271538	Garhshankar	Garhshankar	Hoshiarpur	Hoshiarpur	Punjab	पंजाब	31.2154	76.1415	16955
1271408	Ghagga	Ghagga	Patiala	Patiala	Punjab	पंजाब	30.0197	76.1041	10162
1271386	Ghanaur	Ghanaur	Patiala	Patiala	Punjab	पंजाब	30.3309	76.6120	6985
10684803	Ghoh	Ghoh	Pathankot	Pathankot	Punjab	पंजाब	32.3299	75.6748	6883
1271212	Giddarbaha	Giddarbaha	Muktsar	Muktsar	Punjab	पंजाब	30.1995	74.6663	45370
10261622	Gil	Gil	Ludhiana	Ludhiana	Punjab	पंजाब	30.8469	75.8636	28884
10733738	Gobindgarh	Gobindgarh	Fatehgarh Sahib	Fatehgarh Sahib	Punjab	पंजाब	30.6709	76.3019	82266
10303818	Goniana Mandi	Goniana Mandi	Bathinda	Bathinda	Punjab	पंजाब	30.3168	74.9125	15208
10713768	Goraya	Goraya	Jalandhar	Jalandhar	Punjab	पंजाब	31.1241	75.7724	16462
1270647	Gurdaspur	गुरदासपुर	Gurdaspur	Gurdaspur	Punjab	पंजाब	32.0393	75.4032	77928
1270612	Guru Har Sahai	Guru Har Sahai	Firozpur	Firozpur	Punjab	पंजाब	30.7086	74.4041	17192
1270552	Hadiaya	Hadiaya	Barnala	Barnala	Punjab	पंजाब	30.3276	75.5020	12507
1270523	Hajipur	Hajipur	Hoshiarpur	Hoshiarpur	Punjab	पंजाब	31.9771	75.7544	6091
1270463	Halwara	Halwara	Ludhiana	Ludhiana	Punjab	पंजाब	30.7251	75.6425	9761
1270357	Hariana	Hariana	Hoshiarpur	Hoshiarpur	Punjab	पंजाब	31.6351	75.8389	8928
1269937	Hoshiarpur	Hoshiarpur	Hoshiarpur	Hoshiarpur	Punjab	पंजाब	31.5372	75.9127	168653
10701276	Husainpur	Husainpur	Kapurthala	Kapurthala	Punjab	पंजाब	31.3118	75.3217	15575
1269564	Jagraon	जग्रावं	Ludhiana	Ludhiana	Punjab	पंजाब	30.7878	75.4739	65305
1269488	Jaito	Jaito	Faridkot	Faridkot	Punjab	पंजाब	30.4513	74.8919	37377
1269445	Jalalabad	Jalalabad	Fazilka	Fazilka	Punjab	पंजाब	30.6062	74.2573	39525
1268782	Jalandhar	जलंधर	Jalandhar	Jalandhar	Punjab	पंजाब	31.3256	75.5792	868929
8541484	Jalandhar Cantonment	Jalandhar Cantonment	Jalandhar	Jalandhar	Punjab	पंजाब	31.2942	75.6197	47845
1269269	Jandiala	Jandiala	Jalandhar	Jalandhar	Punjab	पंजाब	31.1593	75.6175	25631
1269267	Jandiala Guru	Jandiala Guru	Amritsar	Amritsar	Punjab	पंजाब	31.5620	75.0277	29232
10684812	Jugial	Jugial	Pathankot	Pathankot	Punjab	पंजाब	32.3684	75.6782	15210
1268475	Kalanaur	Kalanaur	Gurdaspur	Gurdaspur	Punjab	पंजाब	32.0123	75.1506	13671
1267911	Kapurthala Town	कपुरथला	Kapurthala	Kapurthala	Punjab	पंजाब	31.3801	75.3811	98916
1267669	Kartarpur	Kartarpur	Jalandhar	Jalandhar	Punjab	पंजाब	31.4427	75.4985	26701
10926789	Kathanian	Kathanian	Amritsar	Amritsar	Punjab	पंजाब	31.6373	74.7572	10679
10014879	Kauranwali	Kauranwali	Fazilka	Fazilka	Punjab	पंजाब	30.3845	74.0640	5770
1267105	Khamanon Kalan	Khamanon Kalan	Fatehgarh Sahib	Fatehgarh Sahib	Punjab	पंजाब	30.8173	76.3548	10135
13494590	Khambra on Nakodar Road	Khambra on Nakodar Road	Jalandhar	Jalandhar	Punjab	पंजाब	31.2737	75.5575	5483
1267016	Khanna	खन्ना	Ludhiana	Ludhiana	Punjab	पंजाब	30.7055	76.2220	128137
1266960	Kharar	खरड़	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.7463	76.6469	74460
1266787	Khem Karan	Khem Karan	Tarn Taran	Tarn Taran	Punjab	पंजाब	31.1444	74.5594	13446
10713597	Khotran	Khotran	Shahid Bhagat Singh Nagar	Shahid Bhagat Singh Nagar	Punjab	पंजाब	31.2013	75.8015	5046
10684880	Kot	Kot	Pathankot	Pathankot	Punjab	पंजाब	32.4004	75.7217	5406
1266008	Kot Fatah	Kot Fatah	Bathinda	Bathinda	Punjab	पंजाब	30.1132	75.0867	7412
1265974	Kot Isa Khan	Kot Isa Khan	Moga	Moga	Punjab	पंजाब	30.9466	75.1378	12800
1265973	Kot Kapura	Kot Kapura	Faridkot	Faridkot	Punjab	पंजाब	30.5806	74.8261	91979
7279734	Kotkapura	Kotkapura	Faridkot	Faridkot	Punjab	पंजाब	30.5819	74.8330	80741
1265545	Kurali	Kurali	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.8342	76.5768	31060
10433124	Lahauran Bara	Lahauran Bara	Patiala	Patiala	Punjab	पंजाब	30.3967	76.1562	10218
10436674	Lalru	Lalru	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.4917	76.7987	21394
1265007	Laungowal	Laungowal	Sangrur	Sangrur	Punjab	पंजाब	30.1939	75.6809	21880
12501476	Lehragaga	Lehragaga	Sangrur	Sangrur	Punjab	पंजाब	29.9427	75.8014	22588
8402790	Lohian	Lohian	Jalandhar	Jalandhar	Punjab	पंजाब	31.1619	75.2097	10362
7645181	Longowal	Longowal	Sangrur	Sangrur	Punjab	पंजाब	30.1985	75.6819	23851
1264728	Ludhiana	लुधियाना	Ludhiana	Ludhiana	Punjab	पंजाब	30.9120	75.8538	1618879
1264644	Machhiwara	Machhiwara	Ludhiana	Ludhiana	Punjab	पंजाब	30.9156	76.2002	24916
1264456	Mahalpur	Mahalpur	Hoshiarpur	Hoshiarpur	Punjab	पंजाब	31.3619	76.0377	11360
10249538	Mahna	Mahna	Bathinda	Bathinda	Punjab	पंजाब	30.2280	74.9937	27733
1264241	Majitha	Majitha	Amritsar	Amritsar	Punjab	पंजाब	31.7571	74.9589	14503
1264215	Makhu	मखु	Firozpur	Firozpur	Punjab	पंजाब	31.1033	74.9963	14658
1264139	Malaudh	मलौद	Ludhiana	Ludhiana	Punjab	पंजाब	30.6333	75.9356	7567
1264111	Maler Kotla	Maler Kotla	Malerkotla	Malerkotla	Punjab	पंजाब	30.5309	75.8795	135424
1264138	Malout	Malout	Muktsar	Muktsar	Punjab	पंजाब	30.2112	74.4818	81406
8410466	Malsian	Malsian	Jalandhar	Jalandhar	Punjab	पंजाब	31.1300	75.3502	12780
10684916	Mamun	Mamun	Pathankot	Pathankot	Punjab	पंजाब	32.2824	75.6983	32689
1263622	Mansa	Mansa	Mansa	Mansa	Punjab	पंजाब	29.9884	75.4017	82956
10684787	Manwal	Manwal	Pathankot	Pathankot	Punjab	पंजाब	32.3026	75.6757	6496
1263293	Maur	Maur	Bathinda	Bathinda	Punjab	पंजाब	30.0833	75.2500	31849
1264411	Mehatpur	Mehatpur	Jalandhar	Jalandhar	Punjab	पंजाब	31.0494	75.4759	5804
6989988	Mirpur	Mirpur	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.6119	76.8533	5967
1262951	Moga	मोगा	Moga	Moga	Punjab	पंजाब	30.8138	75.1688	163397
6992326	Mohali	Mohali	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.6800	76.7221	166864
11185885	Moonak	Moonak	Sangrur	Sangrur	Punjab	पंजाब	29.8253	75.8906	18141
1262426	Morinda	मोरिंडा	Rupnagar	Rupnagar	Punjab	पंजाब	30.7901	76.4988	24022
1262677	Mubarikpur	Mubarikpur	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.6146	76.8559	5217
1262650	Mudki	Mudki	Firozpur	Firozpur	Punjab	पंजाब	30.7800	74.8811	10415
1262596	Mukerian	Mukerian	Hoshiarpur	Hoshiarpur	Punjab	पंजाब	31.9539	75.6172	29841
1262578	Muktsar	Muktsar	Muktsar	Muktsar	Punjab	पंजाब	30.4743	74.5166	116747
10435845	Mulanpur	Mulanpur	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.8000	76.7436	6165
10256367	Mullanpur	Mullanpur	Ludhiana	Ludhiana	Punjab	पंजाब	30.8546	75.6609	16356
1462735	Mullanwala	Mullanwala	Firozpur	Firozpur	Punjab	पंजाब	31.0619	74.8228	16183
1262319	Nabha	Nabha	Patiala	Patiala	Punjab	पंजाब	30.3758	76.1529	67972
10926723	Nag	Nag	Amritsar	Amritsar	Punjab	पंजाब	31.7301	74.9423	9352
1262097	Nakodar	नकोदार	Jalandhar	Jalandhar	Punjab	पंजाब	31.1259	75.4751	36973
1261922	Nangal	Nangal	Rupnagar	Rupnagar	Punjab	पंजाब	31.3897	76.3757	48497
10926750	Nangli	Nangli	Amritsar	Amritsar	Punjab	पंजाब	31.6863	74.8875	20440
1261764	Narot Mehra	Narot Mehra	Pathankot	Pathankot	Punjab	पंजाब	32.2673	75.5647	8885
1261598	Nawanshahr	नवनशहर	Shahid Bhagat Singh Nagar	Shahid Bhagat Singh Nagar	Punjab	पंजाब	31.1245	76.1161	46024
13494597	Naya Gaon	Naya Gaon	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.7752	76.7931	50869
10436050	Nilpur	Nilpur	Patiala	Patiala	Punjab	पंजाब	30.4689	76.5797	8391
1261235	Nohan	Nohan	Rupnagar	Rupnagar	Punjab	पंजाब	31.0343	76.5710	9439
1261124	Nurmahal	Nurmahal	Jalandhar	Jalandhar	Punjab	पंजाब	31.0966	75.5939	14560
1261120	Nurpur Kalan	Nurpur Kalan	Rupnagar	Rupnagar	Punjab	पंजाब	31.1667	76.4833	9437
1260845	Pail	Pail	Ludhiana	Ludhiana	Punjab	पंजाब	30.7213	76.0605	7923
10316596	Pakhi Khanauri	Pakhi Khanauri	Sangrur	Sangrur	Punjab	पंजाब	29.8427	76.1137	14096
1260137	Pathankot	पठाणकोट	Pathankot	Pathankot	Punjab	पंजाब	32.2748	75.6529	174306
1260107	Patiala	Patiala	Patiala	Patiala	Punjab	पंजाब	30.3362	76.3922	446246
7910929	Patran	Patran	Patiala	Patiala	Punjab	पंजाब	29.9577	76.0486	27963
1260045	Patti	Patti	Tarn Taran	Tarn Taran	Punjab	पंजाब	31.2809	74.8585	40976
1259827	Phagwara	Phagwara	Kapurthala	Kapurthala	Punjab	पंजाब	31.2245	75.7739	100146
1259775	Phillaur	Phillaur	Jalandhar	Jalandhar	Punjab	पंजाब	31.0189	75.7911	24688
10261563	Pratap Singhwala	Pratap Singhwala	Ludhiana	Ludhiana	Punjab	पंजाब	30.9282	75.7786	10843
1259110	Qadian	कादियां	Gurdaspur	Gurdaspur	Punjab	पंजाब	31.8220	75.3766	23632
1259022	Rahon	Rahon	Shahid Bhagat Singh Nagar	Shahid Bhagat Singh Nagar	Punjab	पंजाब	31.0527	76.1191	15676
1258993	Raikot	Raikot	Ludhiana	Ludhiana	Punjab	पंजाब	30.6500	75.6000	28734
13494593	Rail	Rail	Shahid Bhagat Singh Nagar	Shahid Bhagat Singh Nagar	Punjab	पंजाब	30.9990	76.4676	7589
1258903	Raja Sansi	Raja Sansi	Amritsar	Amritsar	Punjab	पंजाब	31.7202	74.8008	14298
1258803	Rajpura	Rajpura	Patiala	Patiala	Punjab	पंजाब	30.4786	76.5928	92301
1258708	Ram Das	Ram Das	Amritsar	Amritsar	Punjab	पंजाब	31.9674	74.9087	6398
10249965	Raman	Raman	Bathinda	Bathinda	Punjab	पंजाब	29.9505	74.9785	22553
1258584	Rampura	Rampura	Bathinda	Bathinda	Punjab	पंजाब	30.2560	75.2412	45639
11184474	Rampura Phul	Rampura Phul	Bathinda	Bathinda	Punjab	पंजाब	30.2756	75.2425	51023
10698040	Raya	Raya	Amritsar	Amritsar	Punjab	पंजाब	31.5423	75.2357	14506
1257951	Ropar	Ropar	Rupnagar	Rupnagar	Punjab	पंजाब	30.9690	76.5269	56038
1257938	Rurka Kalan	Rurka Kalan	Jalandhar	Jalandhar	Punjab	पंजाब	31.1228	75.6996	7467
10434734	Rurki	Rurki	Patiala	Patiala	Punjab	पंजाब	30.3695	76.4741	10509
1257559	Samana	Samana	Patiala	Patiala	Punjab	पंजाब	30.1539	76.1985	54072
10713156	Samrai	Samrai	Jalandhar	Jalandhar	Punjab	पंजाब	31.1788	75.6323	5408
1257503	Samrala	Samrala	Ludhiana	Ludhiana	Punjab	पंजाब	30.8360	76.1932	19678""",
        """1257482	Sanaur	सनौर	Patiala	Patiala	Punjab	पंजाब	30.3018	76.4579	21201
10261694	Sanehwal	Sanehwal	Ludhiana	Ludhiana	Punjab	पंजाब	30.8413	75.9855	22484
1257402	Sangrur	Sangrur	Sangrur	Sangrur	Punjab	पंजाब	30.2451	75.8449	88615
13494592	Sarai Khas	Sarai Khas	Jalandhar	Jalandhar	Punjab	पंजाब	31.4090	75.5112	7044
1257191	Sardulgarh	Sardulgarh	Mansa	Mansa	Punjab	पंजाब	29.6922	75.2361	19219
1257138	Sarna	Sarna	Pathankot	Pathankot	Punjab	पंजाब	32.2631	75.5831	5847
10696949	Satiawala	Satiawala	Firozpur	Firozpur	Punjab	पंजाब	30.9273	74.6456	8724
1256725	Shahkot	Shahkot	Jalandhar	Jalandhar	Punjab	पंजाब	31.0817	75.3371	14488
10713165	Shankar	Shankar	Jalandhar	Jalandhar	Punjab	पंजाब	31.1481	75.5323	5639
1256087	Sirhind	Sirhind	Fatehgarh Sahib	Fatehgarh Sahib	Punjab	पंजाब	30.6432	76.3842	60847
1255878	Sohana	Sohana	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.6887	76.7066	9306
1255652	Srigobindpur	Srigobindpur	Gurdaspur	Gurdaspur	Punjab	पंजाब	31.6895	75.4775	8241
13494594	Sufipind	Sufipind	Jalandhar	Jalandhar	Punjab	पंजाब	31.2775	75.6388	9406
10684789	Sujanpur	Sujanpur	Pathankot	Pathankot	Punjab	पंजाब	32.3162	75.6074	28270
1255488	Sultanpur	Sultanpur	Kapurthala	Kapurthala	Punjab	पंजाब	31.2147	75.1960	16877
1255449	Sunam	Sunam	Sangrur	Sangrur	Punjab	पंजाब	30.1288	75.7994	69069
1255082	Talwandi Bhai	Talwandi Bhai	Firozpur	Firozpur	Punjab	पंजाब	30.8558	74.9298	17285
1255078	Talwandi Sabo	Talwandi Sabo	Bathinda	Bathinda	Punjab	पंजाब	29.9838	75.0820	20589
1255076	Talwara	Talwara	Hoshiarpur	Hoshiarpur	Punjab	पंजाब	31.9376	75.8866	24752
10255848	Tapa	Tapa	Barnala	Barnala	Punjab	पंजाब	30.2979	75.3694	23248
1254868	Tarn Taran	Tarn Taran	Tarn Taran	Tarn Taran	Punjab	पंजाब	31.4519	74.9278	66847
10684809	Tharial	Tharial	Pathankot	Pathankot	Punjab	पंजाब	32.3544	75.6067	5081
10261579	Tharike	Tharike	Ludhiana	Ludhiana	Punjab	पंजाब	30.8667	75.7816	12294
10682270	Tibri	Tibri	Gurdaspur	Gurdaspur	Punjab	पंजाब	32.0031	75.4505	11845
1253685	Urmar	Urmar	Hoshiarpur	Hoshiarpur	Punjab	पंजाब	31.6814	75.6355	23419
6989891	Zerakpur	Zerakpur	Ajitgarh	Ajitgarh	Punjab	पंजाब	30.6562	76.8209	95553
7645176	Zira	ज़ीरा	Firozpur	Firozpur	Punjab	पंजाब	30.9685	74.9911	37498
1279396	Abu	Abu	Sirohi	Sirohi	Rajasthan	राजस्थान	24.5937	72.7176	24981
1279394	Abu Road	Abu Road	Sirohi	Sirohi	Rajasthan	राजस्थान	24.4801	72.7819	55599
1279221	Ahor	Ahor	Jalore	Jalore	Rajasthan	राजस्थान	25.3687	72.7804	16867
13494610	Ajeetgarh	Ajeetgarh	Sikar District	सीकर	Rajasthan	राजस्थान	27.4193	75.8214	15414
1279159	Ajmer	अजमेर	Ajmer	Ajmer	Rajasthan	राजस्थान	26.4521	74.6387	542321
10822641	Akera	Akera	Jaipur	जयपुर	Rajasthan	राजस्थान	27.0121	75.8088	9062
1279115	Aklera	Aklera	Jhalawar District	Jhalawar District	Rajasthan	राजस्थान	24.4129	76.5672	26240
1279019	Aligarh	Aligarh	Tonk	Tonk	Rajasthan	राजस्थान	25.9652	76.0830	7626
1278946	Alwar	अलवर	Alwar	अलवर	Rajasthan	राजस्थान	27.5625	76.6250	322568
1278808	Amet	अमेट	Rajsamand	Rajsamand	Rajasthan	राजस्थान	25.3061	73.9258	17434
1278532	Anta	Anta	Baran	Baran	Rajasthan	राजस्थान	25.1500	76.3000	32377
1278510	Anupgarh	Anupgarh	Ganganagar	श्रीगंगानगर	Rajasthan	राजस्थान	29.1911	73.2086	33309
1278278	Asind	Asind	Bhilwara District	Bhilwara District	Rajasthan	राजस्थान	25.7342	74.3328	16611
1278187	Atru	Atru	Baran	Baran	Rajasthan	राजस्थान	24.8769	76.6611	11141
1278070	Babai	Babai	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	27.8876	75.7622	10620
10347914	Bada	Bada	Ajmer	Ajmer	Rajasthan	राजस्थान	26.0648	75.0216	20372
1277930	Bagar	Bagar	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	28.1878	75.5001	15670
10735248	Bagrana	Bagrana	Jaipur	जयपुर	Rajasthan	राजस्थान	26.8847	75.9324	10790
8440759	Bagru	Bagru	Jaipur	जयपुर	Rajasthan	राजस्थान	26.8107	75.5470	31229
1277699	Bakani	Bakani	Jhalawar District	Jhalawar District	Rajasthan	राजस्थान	24.2862	76.2371	9812
1277590	Bali	Bali	Pali District	Pali District	Rajasthan	राजस्थान	25.1973	73.2912	19880
1277527	Balotra	Balotra	Barmer District	Barmer District	Rajasthan	राजस्थान	25.8324	72.2400	74496
13494608	Banasthali	Banasthali	Tonk	Tonk	Rajasthan	राजस्थान	26.4040	75.8696	12835
1277362	Bandikui	Bandikui	Dausa	Dausa	Rajasthan	राजस्थान	27.0509	76.5733	44664
1277225	Banskhoh	Banskhoh	Jaipur	जयपुर	Rajasthan	राजस्थान	26.8309	76.1521	11150
1277214	Banswara	Banswara	Banswara District	Banswara District	Rajasthan	राजस्थान	23.5411	74.4425	101017
1277194	Baonli	Baonli	Sawai Madhopur	Sawai Madhopur	Rajasthan	राजस्थान	26.3261	76.2283	15300
13494606	Baral	Baral	Ajmer	Ajmer	Rajasthan	राजस्थान	25.9185	74.6294	6344
1277084	Baran	Baran	Baran	Baran	Rajasthan	राजस्थान	25.1000	76.5167	117992
10250924	Bargaon	Bargaon	Udaipur	Udaipur	Rajasthan	राजस्थान	24.6324	73.6826	9193
1276948	Bari	Bari	Dhaulpur	Dhaulpur	Rajasthan	राजस्थान	26.6466	77.6163	62721
1276939	Bari Sadri	Bari Sadri	Chittaurgarh	Chittaurgarh	Rajasthan	राजस्थान	24.4134	74.4733	15713
10815300	Barla	Barla	Ajmer	Ajmer	Rajasthan	राजस्थान	26.4299	74.7271	5111
1276901	Barmer	Barmer	Barmer District	Barmer District	Rajasthan	राजस्थान	25.7457	71.3921	96225
1276767	Basi	Basi	Jaipur	जयपुर	Rajasthan	राजस्थान	26.8315	76.0486	26029
1276754	Basni	Basni	Nagaur District	Nagaur District	Rajasthan	राजस्थान	27.1723	73.6452	29187
1276724	Baswa	Baswa	Dausa	Dausa	Rajasthan	राजस्थान	27.1496	76.5834	22515
13494605	Bay	Bay	Sikar District	सीकर	Rajasthan	राजस्थान	27.3139	75.2959	5936
1276652	Bayana	Bayana	Bharatpur	Bharatpur	Rajasthan	राजस्थान	26.9079	77.2899	38502
1276634	Beawar	Beawar	Ajmer	Ajmer	Rajasthan	राजस्थान	26.1012	74.3203	151152
1276625	Bedla	Bedla	Udaipur	Udaipur	Rajasthan	राजस्थान	24.6345	73.6946	5766
1276615	Begun	Begun	Chittaurgarh	Chittaurgarh	Rajasthan	राजस्थान	24.9833	75.0000	20836
1276589	Behror	बेह्रोर	Alwar	अलवर	Rajasthan	राजस्थान	27.8883	76.2811	29531
1276434	Beriwala	Beriwala	Bikaner District	Bikaner District	Rajasthan	राजस्थान	28.7046	72.6419	11831
1276355	Bhadasar	Bhadasar	Churu District	Churu District	Rajasthan	राजस्थान	28.3146	74.2895	33006
1276330	Bhadra	Bhadra	Hanumangarh	Hanumangarh	Rajasthan	राजस्थान	29.1030	75.1714	40662
1276128	Bharatpur	भरतपुर	Bharatpur	Bharatpur	Rajasthan	राजस्थान	27.2173	77.4901	252838
10249440	Bhauri	Bhauri	Sirohi	Sirohi	Rajasthan	राजस्थान	24.6609	72.9140	15312
1275960	Bhilwara	Bhilwara	Bhilwara District	Bhilwara District	Rajasthan	राजस्थान	25.3471	74.6408	359483
1275959	Bhim	Bhim	Rajsamand	Rajsamand	Rajasthan	राजस्थान	25.7380	74.0801	11568
1275925	Bhindar	Bhindar	Udaipur	Udaipur	Rajasthan	राजस्थान	24.5023	74.1855	17878
1275920	Bhinmal	Bhinmal	Jalore	Jalore	Rajasthan	राजस्थान	24.9994	72.2714	47932
7279747	Bhiwadi	भिवाड़ी	Alwar	अलवर	Rajasthan	राजस्थान	28.2102	76.8606	104921
10165740	Bhugor	Bhugor	Alwar	अलवर	Rajasthan	राजस्थान	27.5169	76.6100	7666
1275803	Bhuma	Bhuma	Sikar District	सीकर	Rajasthan	राजस्थान	27.7833	74.9333	5743
1276092	Bhusawar	भुसवार	Bharatpur	Bharatpur	Rajasthan	राजस्थान	27.0389	77.0485	19946
10250933	Bhuwana	Bhuwana	Udaipur	Udaipur	Rajasthan	राजस्थान	24.6214	73.7082	17665
1275736	Bidasar	Bidasar	Churu District	Churu District	Rajasthan	राजस्थान	27.8360	74.3178	35683
1275708	Bijaynagar	Bijaynagar	Ajmer	Ajmer	Rajasthan	राजस्थान	25.9298	74.6492	32124
1275677	Bijolia	Bijolia	Bhilwara District	Bhilwara District	Rajasthan	राजस्थान	25.1609	75.3233	14140
1275665	Bikaner	बीकानेर	Bikaner District	Bikaner District	Rajasthan	राजस्थान	28.0176	73.3149	644406
1275647	Bilara	Bilara	Jodhpur	जोधपुर	Rajasthan	राजस्थान	26.1807	73.7055	41710
1275441	Bissau	Bissau	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	28.2474	75.0767	23227
10815250	Boraj	Boraj	Ajmer	Ajmer	Rajasthan	राजस्थान	26.4541	74.6103	8780
1275302	Borawar	Borawar	Nagaur District	Nagaur District	Rajasthan	राजस्थान	27.0237	74.6758	24975
13494602	Budhpura	Budhpura	Bundi District	Bundi District	Rajasthan	राजस्थान	25.1127	75.4584	5070
1275103	Bundi	Bundi	Bundi District	Bundi District	Rajasthan	राजस्थान	25.4385	75.6373	104919
1274532	Chaksu	चक्षु	Jaipur	जयपुर	Rajasthan	राजस्थान	26.6051	75.9481	33432
1274772	Chandarun	Chandarun	Nagaur District	Nagaur District	Rajasthan	राजस्थान	26.9270	74.3355	10655
1274496	Chaumu	Chaumu	Jaipur	जयपुर	Rajasthan	राजस्थान	27.1696	75.7223	64417
1274457	Chechat	चेचट	Kota	कोटा	Rajasthan	राजस्थान	24.7667	75.8833	11690
13494603	Chenar Village	Chenar Village	Nagaur District	Nagaur District	Rajasthan	राजस्थान	27.2020	73.7599	5579
1274381	Chhabra	Chhabra	Baran	Baran	Rajasthan	राजस्थान	24.6647	76.8438	32285
1274359	Chhapar	Chhapar	Churu District	Churu District	Rajasthan	राजस्थान	27.8190	74.4394	19744
1276888	Chhipa Barod	Chhipa Barod	Baran	Baran	Rajasthan	राजस्थान	24.6236	76.7078	18837
1274284	Chhoti Sadri	Chhoti Sadri	Pratapgarh	Pratapgarh	Rajasthan	राजस्थान	24.3815	74.7012	18360
1274102	Chidawa	Chidawa	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	28.2394	75.6403	43953
1274080	Chitalwana	Chitalwana	Jalore	Jalore	Rajasthan	राजस्थान	24.9089	71.6607	8141
1274040	Chittorgarh	चित्तोडगढ	Chittaurgarh	Chittaurgarh	Rajasthan	राजस्थान	24.8896	74.6240	116406
1273892	Churu	Churu	Churu District	Churu District	Rajasthan	राजस्थान	28.3041	74.9672	120157
1273528	Danta	Danta	Sikar District	सीकर	Rajasthan	राजस्थान	27.2964	75.1867	15594
1273474	Dariawad	Dariawad	Pratapgarh	Pratapgarh	Rajasthan	राजस्थान	24.1012	74.4431	11368
1273369	Dausa	दौसा	Dausa	Dausa	Rajasthan	राजस्थान	26.8900	76.3358	85960
1273083	Deoli	देवली	Tonk	Tonk	Rajasthan	राजस्थान	25.7573	75.3799	22065
1273153	Deshnoke	देशणोक	Bikaner District	Bikaner District	Rajasthan	राजस्थान	27.7984	73.3430	18470
10165760	Desula	Desula	Alwar	अलवर	Rajasthan	राजस्थान	27.5320	76.6793	7306
1273098	Devgarh	Devgarh	Rajsamand	Rajsamand	Rajasthan	राजस्थान	25.5253	73.9081	17604
1272805	Dhaulpur	Dhaulpur	Dhaulpur	Dhaulpur	Rajasthan	राजस्थान	26.6929	77.8797	133075
1272714	Dhorimanna	Dhorimanna	Barmer District	Barmer District	Rajasthan	राजस्थान	25.2037	71.4369	6513
1272640	Didwana	Didwana	Nagaur District	Nagaur District	Rajasthan	राजस्थान	27.4010	74.5754	53749
1272639	Dig	Dig	Bharatpur	Bharatpur	Rajasthan	राजस्थान	27.4719	77.3256	44999
10165772	Diwakari	Diwakari	Alwar	अलवर	Rajasthan	राजस्थान	27.5553	76.6594	11188
1272201	Dungarpur	Dungarpur	Dungarpur	Dungarpur	Rajasthan	राजस्थान	23.8431	73.7147	47706
10805222	Falna	Falna	Pali District	Pali District	Rajasthan	राजस्थान	25.2674	73.2393	24839
13494614	Fatehnagar	Fatehnagar	Udaipur	Udaipur	Rajasthan	राजस्थान	24.8149	74.0950	22812
1271910	Fatehpur	फ़तेहपुर	Sikar District	सीकर	Rajasthan	राजस्थान	27.9949	74.9563	92595
11185246	Gajsinghpur	Gajsinghpur	Ganganagar	श्रीगंगानगर	Rajasthan	राजस्थान	29.6596	73.4403	9995
1271771	Galiakot	Galiakot	Dungarpur	Dungarpur	Rajasthan	राजस्थान	23.5200	74.0203	6906
1271675	Gangapur	Gangapur	Sawai Madhopur	Sawai Madhopur	Rajasthan	राजस्थान	26.4725	76.7174	120115
1271676	Gangapur	Gangapur	Bhilwara District	Bhilwara District	Rajasthan	राजस्थान	25.2195	74.2603	18777
1271555	Garhi	Garhi	Banswara District	Banswara District	Rajasthan	राजस्थान	23.5901	74.1482	5180
1271085	Gogunda	Gogunda	Udaipur	Udaipur	Rajasthan	राजस्थान	24.7584	73.5298	8751
1270884	Gotan	Gotan	Nagaur District	Nagaur District	Rajasthan	राजस्थान	26.6555	73.7371	17700
10431770	Gothara	Gothara	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	28.0662	75.8177	16933
1270854	Govindgarh	Govindgarh	Alwar	अलवर	Rajasthan	राजस्थान	27.5042	76.9994	11552
1271098	Goyali	Goyali	Sirohi	Sirohi	Rajasthan	राजस्थान	24.8995	72.8304	5728
1270587	Guhala	Guhala	Sikar District	सीकर	Rajasthan	राजस्थान	27.6908	75.6361	6343
1270763	Gulabpura	Gulabpura	Bhilwara District	Bhilwara District	Rajasthan	राजस्थान	25.9045	74.6603	27215
1270458	Hamirgarh	Hamirgarh	Bhilwara District	Bhilwara District	Rajasthan	राजस्थान	25.1877	74.6312	11678
1270407	Hanumangarh	Hanumangarh	Hanumangarh	Hanumangarh	Rajasthan	राजस्थान	29.5818	74.3294	155687
1270317	Harji	Harji	Jalore	Jalore	Rajasthan	राजस्थान	25.2918	72.8598	11380
1270090	Hindaun	हिंडोन	Karauli	Karauli	Rajasthan	राजस्थान	26.7341	77.0352	105452
1269758	Indargarh	Indargarh	Bundi District	Bundi District	Rajasthan	राजस्थान	25.7282	76.1904	7444
1257651	Islampur	Islampur	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	28.1501	75.5399	10247
1269545	Jahazpur	Jahazpur	Bhilwara District	Bhilwara District	Rajasthan	राजस्थान	25.6199	75.2761	20586
1269515	Jaipur	जयपुर	Jaipur	जयपुर	Rajasthan	राजस्थान	26.9196	75.7878	3046163
1269507	Jaisalmer	जेसलमेर	Jaisalmer	Jaisalmer	Rajasthan	राजस्थान	26.9176	70.9039	67604
1269498	Jaitaran	Jaitaran	Pali District	Pali District	Rajasthan	राजस्थान	26.2045	73.9368	22621
1269392	Jalor	जालौर	Jalore	Jalore	Rajasthan	राजस्थान	25.3456	72.6156	54081
1269278	Jamwa Ramgarh	Jamwa Ramgarh	Jaipur	जयपुर	Rajasthan	राजस्थान	27.0202	76.0109	7665
1269163	Jasrasar	Jasrasar	Bikaner District	Bikaner District	Rajasthan	राजस्थान	27.7070	73.8128	8000
1269157	Jaswantpura	Jaswantpura	Jalore	Jalore	Rajasthan	राजस्थान	24.8036	72.4600	5111
13494604	Jhagarwas	Jhagarwas	Nagaur District	Nagaur District	Rajasthan	राजस्थान	26.9148	74.3141	5728""",
        """1269027	Jhalawar	Jhalawar	Jhalawar District	Jhalawar District	Rajasthan	राजस्थान	24.5963	76.1650	66919
1269020	Jhalrapatan	Jhalrapatan	Jhalawar District	Jhalawar District	Rajasthan	राजस्थान	24.5420	76.1724	37506
1268936	Jhunjhunun	Jhunjhunun	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	28.1256	75.3980	118473
1268874	Jobner	जोबनेर	Jaipur	जयपुर	Rajasthan	राजस्थान	26.9726	75.3875	11354
1268865	Jodhpur	जोधपुर	Jodhpur	जोधपुर	Rajasthan	राजस्थान	26.2684	73.0059	1056191
1267213	Kaithoon	Kaithoon	Kota	कोटा	Rajasthan	राजस्थान	25.1241	75.9722	24260
1268266	Kaman	Kaman	Bharatpur	Bharatpur	Rajasthan	राजस्थान	27.6579	77.2691	38040
1268001	Kanor	Kanor	Udaipur	Udaipur	Rajasthan	राजस्थान	24.4344	74.2655	13239
1268000	Kanota	Kanota	Jaipur	जयपुर	Rajasthan	राजस्थान	26.8710	75.9484	11250
1267949	Kanwat	Kanwat	Sikar District	सीकर	Rajasthan	राजस्थान	27.5890	75.6988	7903
1267934	Kapasan	Kapasan	Chittaurgarh	Chittaurgarh	Rajasthan	राजस्थान	24.8894	74.3167	20869
1267923	Kapren	Kapren	Bundi District	Bundi District	Rajasthan	राजस्थान	25.4053	76.0743	20748
1255646	Karanpur	Karanpur	Ganganagar	श्रीगंगानगर	Rajasthan	राजस्थान	29.8404	73.4552	21604
1267819	Karauli	करौली	Karauli	Karauli	Rajasthan	राजस्थान	26.4983	77.0276	82960
1267372	Kawai	Kawai	Baran	Baran	Rajasthan	राजस्थान	24.7564	76.7348	9487
1267336	Kekri	केकड़ी	Ajmer	Ajmer	Rajasthan	राजस्थान	25.9713	75.1499	41890
1267311	Kelwa	Kelwa	Rajsamand	Rajsamand	Rajasthan	राजस्थान	25.1521	73.8433	11712
10803336	Keru	Keru	Jodhpur	जोधपुर	Rajasthan	राजस्थान	26.1925	73.0443	38429
1267226	Keshorai Patan	Keshorai Patan	Bundi District	Bundi District	Rajasthan	राजस्थान	25.2928	75.9395	24627
13494609	Kesrisinghpur	Kesrisinghpur	Ganganagar	श्रीगंगानगर	Rajasthan	राजस्थान	29.9475	73.6212	14010
1267176	Khairabad	Khairabad	Kota	कोटा	Rajasthan	राजस्थान	24.6596	75.9307	11993
10165672	Khairtal	Khairtal	Alwar	अलवर	Rajasthan	राजस्थान	27.8043	76.6386	38298
1267044	Khandela	खण्डेला	Sikar District	सीकर	Rajasthan	राजस्थान	27.6050	75.5020	29044
1267015	Khanpur	Khanpur	Jhalawar District	Jhalawar District	Rajasthan	राजस्थान	24.7324	76.3960	14854
10168655	Kherli	Kherli	Alwar	अलवर	Rajasthan	राजस्थान	27.2736	76.9861	17634
10333211	Kherliganj	Kherliganj	Baran	Baran	Rajasthan	राजस्थान	24.8808	76.6682	7022
1266747	Kherwara	Kherwara	Udaipur	Udaipur	Rajasthan	राजस्थान	23.9859	73.5949	7581
1266744	Khetri	खेतड़ी	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	28.0007	75.7864	18209
1266484	Kishangarh	किशनगढ़	Alwar	अलवर	Rajasthan	राजस्थान	27.8189	76.7297	10288
1266486	Kishangarh	किशनगढ़	Ajmer	Ajmer	Rajasthan	राजस्थान	26.5901	74.8540	154886
1266294	Kolayat	Kolayat	Bikaner District	Bikaner District	Rajasthan	राजस्थान	27.8381	72.9597	9684
13494607	Kolvi	Kolvi	Jhalawar District	Jhalawar District	Rajasthan	राजस्थान	23.9421	75.5986	8584
1266049	Kota	कोटा	Kota	कोटा	Rajasthan	राजस्थान	25.1825	75.8391	1001694
1265961	Kotputli	Kotputli	Jaipur	जयपुर	Rajasthan	राजस्थान	27.7021	76.1991	49202
1265828	Kuchaman	Kuchaman	Nagaur District	Nagaur District	Rajasthan	राजस्थान	27.1474	74.8565	61969
1265821	Kuchera	कुचेरा	Nagaur District	Nagaur District	Rajasthan	राजस्थान	26.9875	73.9711	23468
10253601	Kumbhkot	Kumbhkot	Kota	कोटा	Rajasthan	राजस्थान	24.6183	76.0008	6602
1265655	Kumher	Kumher	Bharatpur	Bharatpur	Rajasthan	राजस्थान	27.3166	77.3708	23540
1265452	Kushalgarh	Kushalgarh	Banswara District	Banswara District	Rajasthan	राजस्थान	23.1990	74.4507	10666
1265331	Ladnun	Ladnun	Nagaur District	Nagaur District	Rajasthan	राजस्थान	27.6531	74.3999	65575
1265246	Lakheri	Lakheri	Bundi District	Bundi District	Rajasthan	राजस्थान	25.6724	76.1769	29572
1265143	Lalsot	Lalsot	Dausa	Dausa	Rajasthan	राजस्थान	26.5595	76.3291	34363
1257203	Lawa Sardargarh	Lawa Sardargarh	Rajsamand	Rajsamand	Rajasthan	राजस्थान	25.2392	73.9891	6600
1265354	Laxmangarh	लक्ष्मणगढ़	Sikar District	सीकर	Rajasthan	राजस्थान	27.8229	75.0275	53392
1264756	Losal	लोसल	Sikar District	सीकर	Rajasthan	राजस्थान	27.4000	74.9167	28504
10192324	Mahu Khurd	Mahu Khurd	Sawai Madhopur	Sawai Madhopur	Rajasthan	राजस्थान	26.4693	76.7325	10971
1264323	Mahwa	महवा	Dausa	Dausa	Rajasthan	राजस्थान	27.0459	76.9315	24846
1264206	Makrana	Makrana	Nagaur District	Nagaur District	Rajasthan	राजस्थान	27.0436	74.7245	94487
1264032	Malpura	Malpura	Tonk	Tonk	Rajasthan	राजस्थान	26.2838	75.3646	36028
1264024	Malsisar	Malsisar	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	28.3536	75.2975	13719
1263917	Mandal	Mandal	Bhilwara District	Bhilwara District	Rajasthan	राजस्थान	25.4413	74.5698	23478
1263911	Mandalgarh	Mandalgarh	Bhilwara District	Bhilwara District	Rajasthan	राजस्थान	25.1941	75.0721	21569
1263820	Mandavla	Mandavla	Jalore	Jalore	Rajasthan	राजस्थान	25.4262	72.5190	6683
1263883	Mandawa	Mandawa	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	28.0554	75.1483	23335
1263880	Mandawar	Mandawar	Alwar	अलवर	Rajasthan	राजस्थान	27.8637	76.5500	10979
1263751	Mangrol	Mangrol	Baran	Baran	Rajasthan	राजस्थान	25.3306	76.5097	25073
1263648	Manohar Thana	Manohar Thana	Jhalawar District	Jhalawar District	Rajasthan	राजस्थान	24.2400	76.8018	11292
1263649	Manoharpur	Manoharpur	Jaipur	जयपुर	Rajasthan	राजस्थान	27.2977	75.9495	28928
1263282	Maoli	Maoli	Udaipur	Udaipur	Rajasthan	राजस्थान	24.7835	73.9839	9199
12519119	Marwar Junction	Marwar Junction	Pali District	Pali District	Rajasthan	राजस्थान	25.7250	73.6033	12004
1262971	Meethari Marwar	मीठड़ी मारवाड़	Nagaur District	Nagaur District	Rajasthan	राजस्थान	27.5761	74.6866	14760
1263120	Merta	मेड़ता सिटी	Nagaur District	Nagaur District	Rajasthan	राजस्थान	26.6486	74.0341	46070
13494612	Merta Road	Merta Road	Nagaur District	Nagaur District	Rajasthan	राजस्थान	26.7227	73.9176	16905
1262796	Morak	Morak	Kota	कोटा	Rajasthan	राजस्थान	24.7266	75.9558	9204
1264195	Mukandgarh	Mukandgarh	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	27.9521	75.2243	18469
1262491	Mundwa	Mundwa	Nagaur District	Nagaur District	Rajasthan	राजस्थान	27.0631	73.8230	17465
1262296	Nadbai	Nadbai	Bharatpur	Bharatpur	Rajasthan	राजस्थान	27.2229	77.1957	26411
1262253	Nagar	नगर	Bharatpur	Bharatpur	Rajasthan	राजस्थान	27.4240	77.0992	25572
1262216	Nagaur	नागौर	Nagaur District	Nagaur District	Rajasthan	राजस्थान	27.2020	73.7339	105218
1262115	Nainwa	नैनवा	Bundi District	Bundi District	Rajasthan	राजस्थान	25.7715	75.8498	19485
13494613	Nandri	Nandri	Jodhpur	जोधपुर	Rajasthan	राजस्थान	26.3116	73.1009	20827
1261882	Napasar	Napasar	Bikaner District	Bikaner District	Rajasthan	राजस्थान	27.9606	73.5591	21750
1261872	Naraina	Naraina	Jaipur	जयपुर	Rajasthan	राजस्थान	26.7907	75.2061	17048
1261727	Nasirabad	Nasirabad	Ajmer	Ajmer	Rajasthan	राजस्थान	26.3047	74.7336	51747
1261711	Nathdwara	Nathdwara	Rajsamand	Rajsamand	Rajasthan	राजस्थान	24.9381	73.8239	42016
1261647	Nawa	Nawa	Nagaur District	Nagaur District	Rajasthan	राजस्थान	27.0195	75.0023	22088
1261613	Nawalgarh	नवलगढ	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	27.8516	75.2738	63948
1261342	Neem ka Thana	Neem ka Thana	Sikar District	सीकर	Rajasthan	राजस्थान	27.7398	75.7865	36231
1261330	Neemrana	Neemrana	Alwar	अलवर	Rajasthan	राजस्थान	27.9919	76.3854	7143
8441115	Nimach	Nimach	Rajasthan	राजस्थान	Rajasthan	राजस्थान	24.4595	74.8662	128561
1261378	Nimaj	Nimaj	Pali District	Pali District	Rajasthan	राजस्थान	26.1500	74.0009	20424
1261369	Nimbahera	Nimbahera	Chittaurgarh	Chittaurgarh	Rajasthan	राजस्थान	24.6217	74.6800	61949
1261614	Niwai	Niwai	Tonk	Tonk	Rajasthan	राजस्थान	26.3607	75.9184	37765
1261234	Nohar	नोहर	Hanumangarh	Hanumangarh	Rajasthan	राजस्थान	29.1829	74.7706	49835
1261227	Nokha	Nokha	Bikaner District	Bikaner District	Rajasthan	राजस्थान	27.5616	73.4714	62699
1261158	Nua	Nua	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	28.0439	75.2719	6049
1260938	Padampur	Padampur	Ganganagar	श्रीगंगानगर	Rajasthan	राजस्थान	29.7089	73.6254	18454
1260821	Pakhar	Pakhar	Dausa	Dausa	Rajasthan	राजस्थान	27.1174	76.9109	11960
1260716	Pali	Pali	Pali District	Pali District	Rajasthan	राजस्थान	25.7728	73.3234	230075
1260232	Partapur	Partapur	Banswara District	Banswara District	Rajasthan	राजस्थान	23.5928	74.1740	10758
1260221	Parvatsar	Parvatsar	Nagaur District	Nagaur District	Rajasthan	राजस्थान	26.8860	74.7660	15405
1259813	Phalodi	फलोदी	Jodhpur	जोधपुर	Rajasthan	राजस्थान	27.1310	72.3683	49914
1259744	Phulera	Phulera	Jaipur	जयपुर	Rajasthan	राजस्थान	26.8740	75.2417	26091
1259693	Pilani	Pilani	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	28.3672	75.6035	29741
1259688	Pilibangan	Pilibangan	Hanumangarh	Hanumangarh	Rajasthan	राजस्थान	29.4496	74.1009	37288
1259638	Pindwara	Pindwara	Sirohi	Sirohi	Rajasthan	राजस्थान	24.7975	73.0550	24487
1259608	Pipar	Pipar	Jodhpur	जोधपुर	Rajasthan	राजस्थान	26.3844	73.5439	36810
1259540	Pirawa	Pirawa	Jhalawar District	Jhalawar District	Rajasthan	राजस्थान	24.1551	76.0273	12807
1259460	Pokaran	Pokaran	Jaisalmer	Jaisalmer	Rajasthan	राजस्थान	26.9201	71.9163	23554
1259338	Pratapgarh	Pratapgarh	Pratapgarh	Pratapgarh	Rajasthan	राजस्थान	24.0322	74.7816	42079
1259148	Pushkar	पुष्कर	Ajmer	Ajmer	Rajasthan	राजस्थान	26.4902	74.5521	21626
1258972	Raipur	Raipur	Pali District	Pali District	Rajasthan	राजस्थान	26.0426	74.0237	17537
1258950	Raisinghnagar	Raisinghnagar	Ganganagar	श्रीगंगानगर	Rajasthan	राजस्थान	29.5358	73.4492	29626
1258930	Rajakhera	Rajakhera	Dhaulpur	Dhaulpur	Rajasthan	राजस्थान	26.8980	78.1710	33666
1258928	Rajaldesar	Rajaldesar	Churu District	Churu District	Rajasthan	राजस्थान	28.0285	74.4744	27419
1258868	Rajgarh	राजगढ़	Churu District	Churu District	Rajasthan	राजस्थान	28.6420	75.3861	59193
1258869	Rajgarh	Rajgarh	Alwar	अलवर	Rajasthan	राजस्थान	27.2373	76.6224	26953
1258797	Rajsamand	Rajsamand	Rajsamand	Rajsamand	Rajasthan	राजस्थान	25.0714	73.8798	67798
1258776	Rakhabh Dev	Rakhabh Dev	Udaipur	Udaipur	Rajasthan	राजस्थान	24.0756	73.6930	9171
1258692	Ramganj Mandi	Ramganj Mandi	Kota	कोटा	Rajasthan	राजस्थान	24.6465	75.9433	41328
1258674	Ramgarh	Ramgarh	Sikar District	सीकर	Rajasthan	राजस्थान	28.1710	74.9797	33024
1258677	Ramgarh	Ramgarh	Sikar District	सीकर	Rajasthan	राजस्थान	27.2510	75.1789	29834
1258562	Ramsin	Ramsin	Jalore	Jalore	Rajasthan	राजस्थान	25.0051	72.5471	8376
1258478	Rani	Rani	Pali District	Pali District	Rajasthan	राजस्थान	25.3503	73.3089	13880
1258395	Ras	Ras	Pali District	Pali District	Rajasthan	राजस्थान	26.3058	74.1953	9511
1258366	Ratangarh	Ratangarh	Churu District	Churu District	Rajasthan	राजस्थान	28.0814	74.6185	71124
1332363	Ratannagar	Ratannagar	Churu District	Churu District	Rajasthan	राजस्थान	28.2134	74.9552	12841
1258297	Rawatbhata	Rawatbhata	Chittaurgarh	Chittaurgarh	Rajasthan	राजस्थान	24.9298	75.5921	37699
1258295	Rawatsar	Rawatsar	Hanumangarh	Hanumangarh	Rajasthan	राजस्थान	29.2672	74.4029	35102
1258140	Reengus	रींगस	Sikar District	सीकर	Rajasthan	राजस्थान	27.3636	75.5684	26139
1266485	Renwal	Renwal	Jaipur	जयपुर	Rajasthan	राजस्थान	27.1577	75.3581	29201
1258204	Reodhar	Reodhar	Sirohi	Sirohi	Rajasthan	राजस्थान	24.6197	72.5262	8117
1257985	Run	Run	Nagaur District	Nagaur District	Rajasthan	राजस्थान	26.8430	73.7931	9241
1257865	Sadri	Sadri	Pali District	Pali District	Rajasthan	राजस्थान	25.1855	73.4529	27390
12501475	Sadulshahar	Sadulshahar	Ganganagar	श्रीगंगानगर	Rajasthan	राजस्थान	29.9087	74.1757	24980
1257819	Sagwara	Sagwara	Dungarpur	Dungarpur	Rajasthan	राजस्थान	23.6795	74.0201	29439
1257588	Salumbar	Salumbar	Udaipur	Udaipur	Rajasthan	राजस्थान	24.1352	74.0444	16557
1257539	Sambhar	Sambhar	Jaipur	जयपुर	Rajasthan	राजस्थान	26.9081	75.1914	22828
1257528	Samdari	समदड़ी	Barmer District	Barmer District	Rajasthan	राजस्थान	25.8130	72.5788	17915
1257477	Sanchor	Sanchor	Jalore	Jalore	Rajasthan	राजस्थान	24.7536	71.7728	32875
1257429	Sangaria	Sangaria	Hanumangarh	Hanumangarh	Rajasthan	राजस्थान	29.7989	74.4668	38638
10803337	Sangaria	Sangaria	Jodhpur	जोधपुर	Rajasthan	राजस्थान	26.1887	73.0265	22853
1257410	Sangod	Sangod	Kota	कोटा	Rajasthan	राजस्थान	24.9271	76.2865	21846
10792147	Santpur	Santpur	Sirohi	Sirohi	Rajasthan	राजस्थान	24.4705	72.7703	9186
1257294	Sapotra	Sapotra	Karauli	Karauli	Rajasthan	राजस्थान	26.2928	76.7522	6716
1257198	Sardarshahr	Sardarshahr	Churu District	Churu District	Rajasthan	राजस्थान	28.4406	74.4910	95911
10347952	Sarwar	सरवाड़	Ajmer	Ajmer	Rajasthan	राजस्थान	26.2425	75.1287	20372
10253590	Satalkheri	Satalkheri	Kota	कोटा	Rajasthan	राजस्थान	24.6522	75.9983	15617
1256952	Sawa	Sawa	Chittaurgarh	Chittaurgarh	Rajasthan	राजस्थान	24.7589	74.5799	11923
1256949	Sawai Madhopur	सवाई माधोपुर	Sawai Madhopur	Sawai Madhopur	Rajasthan	राजस्थान	26.0230	76.3441	121106
1257093	Sawar	सावर	Ajmer	Ajmer	Rajasthan	राजस्थान	25.7557	75.2229	20000
8453448	Semarwara	Semarwara	Dungarpur	Dungarpur	Rajasthan	राजस्थान	23.5668	73.7427	6891
1256727	Shahjahanpur	Shahjahanpur	Alwar	अलवर	Rajasthan	राजस्थान	27.9974	76.4491	9837
1256705	Shahpura	Shahpura	Jaipur	जयपुर	Rajasthan	राजस्थान	27.3912	75.9596	33895
1256706	Shahpura	Shahpura	Bhilwara District	Bhilwara District	Rajasthan	राजस्थान	25.6209	74.9249	29259
1256598	Sheoganj	Sheoganj	Sirohi	Sirohi	Rajasthan	राजस्थान	25.1392	73.0678	28053
10701315	Siat	Siat	Pali District	Pali District	Rajasthan	राजस्थान	25.8879	73.7385	12472
1256320	Sikar	सीकर	Sikar District	सीकर	Rajasthan	राजस्थान	27.6121	75.1400	244497
1256167	Singhana	Singhana	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	28.0996	75.8389	11372
1256070	Sir Muttra	Sir Muttra	Dhaulpur	Dhaulpur	Rajasthan	राजस्थान	26.5150	77.3721	17988""",
        """1256067	Sirohi	सिरोही	Sirohi	Sirohi	Rajasthan	राजस्थान	24.8884	72.8479	39229
1255925	Siwana	Siwana	Barmer District	Barmer District	Rajasthan	राजस्थान	25.6515	72.4224	22067
1255860	Sojat	सॉजत	Pali District	Pali District	Rajasthan	राजस्थान	25.9249	73.6663	43023
1255654	Sri Dungargarh	Sri Dungargarh	Bikaner District	Bikaner District	Rajasthan	राजस्थान	28.0962	74.0087	53294
1271685	Sri Ganganagar	श्रीगंगानगर	Ganganagar	श्रीगंगानगर	Rajasthan	राजस्थान	29.9201	73.8750	237780
1255643	Sri Madhopur	Sri Madhopur	Sikar District	सीकर	Rajasthan	राजस्थान	27.4660	75.5974	31366
1255560	Sujangarh	Sujangarh	Churu District	Churu District	Rajasthan	राजस्थान	27.7000	74.4667	183808
1255551	Suket	Suket	Kota	कोटा	Rajasthan	राजस्थान	24.6461	76.0417	22319
8224613	Sumerpur	Sumerpur	Pali District	Pali District	Rajasthan	राजस्थान	25.1543	73.0816	39132
1255425	Sunel	सुनेल	Jhalawar District	Jhalawar District	Rajasthan	राजस्थान	24.3707	75.9571	15840
1255383	Surajgarh	Surajgarh	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	28.3101	75.7327	21666
1255361	Suratgarh	सूरतगढ़	Ganganagar	श्रीगंगानगर	Rajasthan	राजस्थान	29.3215	73.8998	70536
1255213	Takhatgarh	तखतगढ़	Pali District	Pali District	Rajasthan	राजस्थान	25.3224	73.0049	17285
1254684	Talera	Talera	Bundi District	Bundi District	Rajasthan	राजस्थान	25.3158	75.7328	7203
1254933	Tapukrah	Tapukrah	Alwar	अलवर	Rajasthan	राजस्थान	28.1107	76.8327	9471
1254908	Taranagar	Taranagar	Churu District	Churu District	Rajasthan	राजस्थान	28.6686	75.0321	32640
1254538	Tijara	Tijara	Alwar	अलवर	Rajasthan	राजस्थान	27.9341	76.8554	24747
1254283	Todabhim	तोडाभीम	Karauli	Karauli	Rajasthan	राजस्थान	26.9167	76.8167	22977
1254282	Todaraisingh	टोडारायसिंह	Tonk	Tonk	Rajasthan	राजस्थान	26.0240	75.4818	23559
10818104	Todi	Todi	Bhilwara District	Bhilwara District	Rajasthan	राजस्थान	25.1123	74.2605	6816
1254241	Tonk	टोंक	Tonk	Tonk	Rajasthan	राजस्थान	26.1664	75.7882	165294
1253985	Udaipur	Udaipur	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	27.7230	75.4718	30264
1253986	Udaipur	उदयपुर	Udaipur	Udaipur	Rajasthan	राजस्थान	24.5858	73.7135	451100
8224612	Udaipurwati	Udaipurwati	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	27.7301	75.4716	29236
1253947	Udpura	Udpura	Kota	कोटा	Rajasthan	राजस्थान	24.7336	75.9751	10051
1253751	Uniara	Uniara	Tonk	Tonk	Rajasthan	राजस्थान	26.1534	75.2152	11441
1253752	Uniara	Uniara	Tonk	Tonk	Rajasthan	राजस्थान	25.9150	76.0260	12551
13494611	Vidyavihar	Vidyavihar	Jhunjhunu District	Jhunjhunu District	Rajasthan	राजस्थान	28.3681	75.5840	15644
1277745	Viratnagar	Viratnagar	Jaipur	जयपुर	Rajasthan	राजस्थान	27.4354	76.1830	20568
1252885	Weir	Weir	Bharatpur	Bharatpur	Rajasthan	राजस्थान	27.0186	77.1764	19385
1271631	Gangtok	गंगटोक	Gangtok	Gangtok	Sikkim	Sikkim	27.3257	88.6122	100286
7279751	Jorethang	Jorethang	Sikkim	Sikkim	Sikkim	Sikkim	27.1070	88.3233	9009
1262029	Namchi	Namchi	Namchi	Namchi	Sikkim	Sikkim	27.1649	88.3638	12190
1258484	Rangpo	Rangpo	Pakyong	Pakyong	Sikkim	Sikkim	27.1773	88.5336	10450
1258174	Rhenok	Rhenok	Pakyong	Pakyong	Sikkim	Sikkim	27.1782	88.6467	5883
1256126	Singtam	Singtam	Gangtok	Gangtok	Sikkim	Sikkim	27.2347	88.5017	6133
1279405	Abiramam	Abiramam	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.4423	78.4399	8144
11680722	Achanputtur	Achanputtur	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	9.0414	77.2969	13566
1279385	Acharapakkam	Acharapakkam	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.4028	79.8170	10362
11655782	Acharipallam Vaniyakudi	Acharipallam Vaniyakudi	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1743	77.3849	16822
11563086	Achchippatti	Achchippatti	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.6998	77.0125	9849
13494660	Adaikkakuzhi	Adaikkakuzhi	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3078	77.1411	8888
11460609	Adigaratti	Adigaratti	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.3344	76.6971	14178
1278204	Adirampattinam	Adirampattinam	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.3406	79.3791	31066
13494692	Adiyanuthu	Adiyanuthu	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.3308	77.9812	17851
1279318	Aduthurai	Aduthurai	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	11.0154	79.4809	11705
11677565	Agaram	Agaram	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.4433	77.9485	15610
1279282	Agastiswaram	Agastiswaram	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.0996	77.5215	9717
11488167	Agrahara Samakkulam	Agrahara Samakkulam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.1528	77.0110	10289
11664491	Airavadanallur	Airavadanallur	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9057	78.1552	7423
11656767	Alagappapuram	Alagappapuram	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1468	77.5413	9626
1279084	Alagapuram	Alagapuram	Kallakurichi district	Kallakurichi district	Tamil Nadu	Tamil Nadu	11.8871	78.9176	8345
1466038	Alamadi	Alamadi	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.2092	80.1097	7424
13494650	Alamelumangapuram	Alamelumangapuram	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9422	79.1869	7900
11556989	Alampalaiyam	Alampalaiyam	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.3635	77.7677	20286
1279063	Alandurai	Alandurai	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9532	76.7900	7221
1279062	Alanganallur	Alanganallur	Madurai	Madurai	Tamil Nadu	Tamil Nadu	10.0470	78.0903	12331
1279061	Alangayam	Alangayam	Tirupattur district	Tirupattur district	Tamil Nadu	Tamil Nadu	12.6224	78.7521	18327
1279059	Alangudi	Alangudi	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	10.3606	78.9849	12367
1279058	Alangulam	Alangulam	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	8.8640	77.4994	28558
1465883	Alapakam	Alapakam	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.8944	80.1111	14390
1279056	Alappakkam	Alappakkam	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.5990	79.7189	5585
11446049	Alappakkam	Alappakkam	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.6760	79.9954	9404
1278999	Aliyabad	Aliyabad	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.6317	79.2164	14304
13494716	Allapuram	Allapuram	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.8951	79.1279	31211
1278983	Allinagaram	Allinagaram	Theni	Theni	Tamil Nadu	Tamil Nadu	10.0274	77.4781	94453
11655763	Alur	Alur	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1931	77.3643	15063
1278943	Alwa Tirunagari	Alwa Tirunagari	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.6064	77.9398	9289
1278944	Alwarkurichchi	Alwarkurichchi	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	8.7838	77.3952	10045
1278841	Ambasamudram	अम्बसमुद्राम	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.7107	77.4519	35645
1278840	Ambattur	Ambattur	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.0982	80.1615	466205
1278815	Ambur	अम्बुर	Tirupattur district	Tirupattur district	Tamil Nadu	Tamil Nadu	12.7916	78.7164	114608
13494700	Ammainaickanur	Ammainaickanur	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.1671	77.9132	19257
11423479	Ammanur	Ammanur	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	13.0650	79.6530	7731
1278753	Ammapattinam	Ammapattinam	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	10.0153	79.2314	6652
1278751	Ammapettai	Ammapettai	Erode	Erode	Tamil Nadu	Tamil Nadu	11.6197	77.7426	8552
1278752	Ammapettai	Ammapettai	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.7948	79.3199	14572
11184126	Ammavarikuppam	Ammavarikuppam	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.1779	79.4128	10750
11441203	Ammur	Ammur	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.9750	79.3628	12513
1278692	Anaimalai	अनैमली	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.5830	76.9344	17208
11664525	Anaiyur	Anaiyur	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9615	78.1118	63917
11442597	Anantapuram	Anantapuram	Villupuram	Villupuram	Tamil Nadu	Tamil Nadu	12.1186	79.3822	6892
11184131	Andipalayam	Andipalayam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.0925	77.3123	25539
1278625	Andippatti	Andippatti	Theni	Theni	Tamil Nadu	Tamil Nadu	9.9980	77.6210	27287
11186282	Anjugramam	Anjugramam	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.1544	77.5781	10982
11604573	Annal Agraharam	Annal Agraharam	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.9485	79.3683	11129
1278546	Annamalainagar	Annamalainagar	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.4000	79.7333	16289
1278541	Annavasal	Annavasal	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	10.4606	78.7003	8906
1278539	Annur	अन्नुर	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.2362	77.1051	20079
1278622	Anthiyur	Anthiyur	Erode	Erode	Tamil Nadu	Tamil Nadu	11.5751	77.5904	21086
11664493	Anuppanadi	Anuppanadi	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9040	78.1433	26158
13494685	Anuppankulam	Anuppankulam	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.4194	77.8430	13526
11522022	Appukkudal	Appukkudal	Erode	Erode	Tamil Nadu	Tamil Nadu	11.4685	77.5766	10610
11522908	Arachchalur	Arachchalur	Erode	Erode	Tamil Nadu	Tamil Nadu	11.1627	77.7007	12034
11676587	Arakandanallur	Arakandanallur	Kallakurichi district	Kallakurichi district	Tamil Nadu	Tamil Nadu	11.9720	79.2228	5713
1278471	Arakkonam	Arakkonam	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	13.0845	79.6705	79080
1278463	Aramboli	Aramboli	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2496	77.5216	22846
1278448	Arantangi	Arantangi	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	10.1723	78.9912	40814
11488257	Arasur	Arasur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0866	77.1146	11510
1278435	Aravakkurichchi	Aravakkurichchi	Karur	Karur	Tamil Nadu	Tamil Nadu	10.7760	77.9087	12412
1278432	Arcot	Arcot	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.9057	79.3190	55955
1278409	Arimalam	Arimalam	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	10.2550	78.8840	8948
1278405	Ariyalur	Ariyalur	Ariyalur	Ariyalur	Tamil Nadu	Tamil Nadu	11.1385	79.0756	29144
13494641	Ariyur	Ariyur	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.8756	79.1034	7251
1278454	Arni	Arni	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.6677	79.2853	63671
8224697	Arumanai	Arumanai	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3670	77.2433	16283
11664437	Arumbanur	Arumbanur	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9944	78.1924	6148
1278344	Arumbavur	Arumbavur	Perambalur	Perambalur	Tamil Nadu	Tamil Nadu	11.3810	78.7297	12467
1278343	Arumuganeri	Arumuganeri	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.5688	78.0909	27266
1278340	Aruppukkottai	Aruppukkottai	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.5096	78.0959	87722
1278433	Aruvankad	Aruvankad	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.3631	76.7579	5175
13494681	Ashokapuram	Ashokapuram	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.1017	76.9545	12993
1278185	Attani	Attani	Erode	Erode	Tamil Nadu	Tamil Nadu	11.5221	77.5122	8430
11682203	Attanur	Attanur	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.5006	78.1356	9827
1278182	Attayampatti	अत्तयामपट्टी	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5327	78.0536	13852
11676044	Attimarappatti	Attimarappatti	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.7399	78.1053	22218
11664990	Attippatti	Attippatti	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.4939	78.1271	8384
10790583	Attippattu	Attippattu	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.2633	80.2911	11034
1278173	Attur	अत्तुर	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5941	78.6014	61793
11655518	Attur	Attur	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3224	77.2558	11910
11532626	Avadattur	Avadattur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.7013	77.8638	9869
1278130	Avadi	Avadi	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.1147	80.1098	345996
11333814	Avalepalli	Avalepalli	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.7714	77.8594	17859
11522812	Avalpundurai	Avalpundurai	Erode	Erode	Tamil Nadu	Tamil Nadu	11.2310	77.7182	11789
11664565	Avaniyapuram	Avaniyapuram	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.8818	78.1125	89635
1278124	Avinashi	Avinashi	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1930	77.2686	28868
11655558	Ayakod	Ayakod	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3457	77.2987	8874
1278100	Ayakudi	Ayakudi	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.4499	77.5520	27156
11680754	Ayikudi	Ayikudi	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	9.0032	77.3449	15129
11682168	Ayodhyapattanam	Ayodhyapattanam	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6755	78.2409	11517
11186287	Ayyalur	Ayyalur	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.4818	78.1564	17100
1278091	Ayyampalaiyam	Ayyampalaiyam	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.2253	77.7485	12175
1278090	Ayyampettai	Ayyampettai	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.9014	79.1798	16263
11532784	Ayyanur Teppakkuttai	Ayyanur Teppakkuttai	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5960	77.9839	6986
1279083	Azhagiapandipuram	Azhagiapandipuram	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3007	77.4439	11392
11684538	Balakrishnanpatti	Balakrishnanpatti	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	11.2389	78.4858	8635
13494714	Balakrishnapuram	Balakrishnapuram	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.3591	78.0026	25627
11583672	Balasamudram	Balasamudram	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.4191	77.4992	14179
1276978	Bargur	Bargur	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.5429	78.3573	16366
1276487	Belur	Belur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.7075	78.4144	9281
1276037	Bhavani	Bhavani	Erode	Erode	Tamil Nadu	Tamil Nadu	11.4455	77.6821	39744
13494648	Bhavanisagar	Bhavanisagar	Erode	Erode	Tamil Nadu	Tamil Nadu	11.4806	77.1291	7710
11661831	Bhikshandarkovil	Bhikshandarkovil	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.8827	78.7046	17257
1275659	Bikkatti	Bikkatti	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.2772	76.6257	5864
1275388	Bodinayakkanur	Bodinayakkanur	Theni	Theni	Tamil Nadu	Tamil Nadu	10.0117	77.3498	75680
11682015	Bomminayakkanpatti	Bomminayakkanpatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6823	78.0545	12448
1275775	Boothapandi	Boothapandi	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2659	77.4461	15931
11520198	Boyampalaiyam	Boyampalaiyam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1487	77.3537	40503
11522310	Brahmana Periya Agraharam	Brahmana Periya Agraharam	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3690	77.7063	24798
11660340	Budipuram	Budipuram	Theni	Theni	Tamil Nadu	Tamil Nadu	10.0035	77.4458	11022""",
        """11655756	Chandapuram	Chandapuram	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1584	77.3646	14598
13494627	Chathirareddipatti	Chathirareddipatti	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.6254	77.9667	5360
13494639	Chatrapatti	Chatrapatti	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.3448	77.9206	6948
11655968	Chembagaramanpudur	Chembagaramanpudur	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2461	77.4907	5028
1274430	Chengalpattu	चेंगलपट्टु	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.6918	79.9766	65689
1274429	Chengam	Chengam	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.3089	78.7914	26980
11520104	Chengappalli	Chengappalli	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1989	77.4231	6587
13494626	Chennagiri	Chennagiri	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5360	78.0680	5338
1264527	Chennai	चेन्नई	Chennai	Chennai	Tamil Nadu	Tamil Nadu	13.0878	80.2785	4681087
13494653	Chennasamudram	Chennasamudram	Erode	Erode	Tamil Nadu	Tamil Nadu	11.0585	77.8996	8111
1274422	Chennimalai	Chennimalai	Erode	Erode	Tamil Nadu	Tamil Nadu	11.1638	77.6039	16268
1274414	Cheranmahadevi	Cheranmahadevi	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.6755	77.5696	18327
1274393	Chetput	Chetput	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.4640	79.3484	19827
11677688	Chettinayakkanpatti	Chettinayakkanpatti	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.3940	77.9754	17701
1274389	Chettipalaiyam	Chettipalaiyam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9125	77.0370	24080
11520182	Chettipalaiyam	Chettipalaiyam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1667	77.3350	37620
1254322	Cheyyar	Cheyyar	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.6605	79.5431	37802
1274383	Cheyyur	चेय्यर	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.3495	80.0030	11060
1274256	Chidambaram	चिदंबरम	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.3993	79.6914	62153
11657280	Chinna Andankovil	Chinna Andankovil	Karur	Karur	Tamil Nadu	Tamil Nadu	10.9511	78.0681	19779
11583633	Chinna Kalaiyamputtur	Chinna Kalaiyamputtur	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.4714	77.4657	5162
1274146	Chinna Salem	Chinna Salem	Kallakurichi district	Kallakurichi district	Tamil Nadu	Tamil Nadu	11.6342	78.8741	25106
11578838	Chinnakkampalaiyam	Chinnakkampalaiyam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	10.7064	77.4575	11546
11184821	Chinnalapatti	Chinnalapatti	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.2848	77.9233	26285
11682427	Chinnamanali	Chinnamanali	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.3943	78.0841	6878
1274151	Chinnamanur	Chinnamanur	Theni	Theni	Tamil Nadu	Tamil Nadu	9.8400	77.3811	42305
11563088	Chinnampalaiyam	Chinnampalaiyam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.6604	77.0248	8695
11683702	Chinnamudalippatti	Chinnamudalippatti	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.2437	78.1766	8928
1465595	Chinnasekkadu	Chinnasekkadu	Chennai	Chennai	Tamil Nadu	Tamil Nadu	13.1609	80.2573	12396
11461663	Chinnatadagam	Chinnatadagam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0816	76.8674	8407
11461739	Chinnavadampatti	Chinnavadampatti	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0615	76.9838	20122
11488301	Chinniyampalaiyam	Chinniyampalaiyam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0561	77.0644	8232
11682118	Chittanur	Chittanur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6724	78.0881	10199
11677885	Chittayankottai	Chittayankottai	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.2686	77.8327	13634
1255958	Chittode	Chittode	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3946	77.6588	8550
11680409	Chokkanathapuram	Chokkanathapuram	Theni	Theni	Tamil Nadu	Tamil Nadu	9.9921	77.3566	15625
1274006	Cholapuram	Cholapuram	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	9.3519	77.5684	6557
11604014	Cholapuram	Cholapuram	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	11.0542	79.4126	6803
13494637	Choozhal	Choozhal	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3101	77.1280	6807
1273865	Coimbatore	कोइंबतूर	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0055	76.9661	2136916
1266322	Colachel	Colachel	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1794	77.2582	23227
1273833	Coonoor	कुन्नूर	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.3498	76.7938	45494
1273810	Covelong	Covelong	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.7865	80.2506	8124
1273802	Cuddalore	कडलूर	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.7562	79.7669	173636
1268246	Cumbum	Cumbum	Theni	Theni	Tamil Nadu	Tamil Nadu	9.7365	77.2847	68090
11186365	Dalavaipatti	Dalavaipatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6614	78.0834	7732
11680687	Dalavaypuram	Dalavaypuram	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.3918	77.4977	5474
11345747	Damalerimuttur	Damalerimuttur	Tirupattur district	Tirupattur district	Tamil Nadu	Tamil Nadu	12.5361	78.5666	5250
11604574	Darasuram	Darasuram	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.9499	79.3561	15326
11682081	Dasinayakkanpatti	Dasinayakkanpatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6089	78.1438	5857
1466064	Dasiripuram	Dasiripuram	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.1242	80.0300	9251
1273272	Denkanikota	Denkanikota	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.5301	77.7889	24252
1273145	Desur	Desur	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.4373	79.4814	5312
1273132	Devadanapatti	देवदानपट्टी	Theni	Theni	Tamil Nadu	Tamil Nadu	10.1467	77.6439	19285
1273128	Devakottai	देवकोट्टई	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	9.9470	78.8233	51865
11453083	Devarshola	Devarshola	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.5437	76.4404	24954
1273129	Devikapuram	Devikapuram	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.4981	79.2531	9800
1273088	Devipattinam	Devipattinam	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.4776	78.8956	11599
1273033	Dhali	Dhali	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	10.5105	77.1881	6494
1272873	Dharapuram	धारापुरम	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	10.7383	77.5322	72291
11655802	Dharmapuram	Dharmapuram	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1203	77.3890	17476
1272847	Dharmapuri	धर्मपुरी	Dharmapuri	Dharmapuri	Tamil Nadu	Tamil Nadu	12.1277	78.1579	68619
1272543	Dindigul	दिंडुक्कल	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.3690	77.9804	292512
1272156	Dusi	Dusi	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.7757	79.6789	5577
13494712	Edaicode	Edaicode	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3825	77.1983	25378
1465996	Elandacheri	Elandacheri	Chennai	Chennai	Tamil Nadu	Tamil Nadu	13.1898	80.2710	12119
11556871	Elandakuttai	Elandakuttai	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.4060	77.7750	16160
11519576	Elattur	Elattur	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3866	77.3080	7827
1272074	Elayirampannai	Elayirampannai	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.2703	77.8249	6814
11663358	Ellakkudi	Ellakkudi	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.8060	78.7503	16244
1272053	Elumalai	एलुमलइ	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.8650	77.6992	15746
1272027	Eral	एरल	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.6258	78.0228	9478
11532789	Eranapuram	Eranapuram	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5581	77.9893	8871
1272023	Eraniel	Eraniel	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2059	77.3173	10375
1272020	Eriyodu	Eriyodu	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.5172	78.0627	8890
1272013	Erode	इरोड	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3428	77.7274	521891
1272001	Erumaippatti	Erumaippatti	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.1467	78.2900	12085
11682195	Erumapalaiyam	Erumapalaiyam	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6324	78.1695	10220
11656566	Eruvadi	Eruvadi	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.4439	77.6044	18067
1271984	Ettaiyapuram	Ettaiyapuram	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	9.1441	77.9907	12956
1271983	Ettapur	Ettapur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6624	78.4764	10968
11500522	Ettimadai	Ettimadai	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.8911	76.9087	9352
13494711	Ezhudesam	Ezhudesam	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2651	77.1421	24657
13494663	Gandhinagar	Gandhinagar	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9547	79.1407	9114
13494631	Gandipuram	Gandipuram	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1796	77.4449	6106
1271692	Gangaikondan	Gangaikondan	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.8578	77.7802	10779
11601671	Gangaikondan	Gangaikondan	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.5389	79.4765	6434
1271663	Gangavalli	Gangavalli	Salem	Salem	Tamil Nadu	Tamil Nadu	11.4983	78.6497	12015
11661643	Ganguvarpatti	Ganguvarpatti	Theni	Theni	Tamil Nadu	Tamil Nadu	10.1694	77.6974	11942
1271199	Gingee	गिन्जी	Villupuram	Villupuram	Tamil Nadu	Tamil Nadu	12.2528	79.4173	27045
1270947	Gobichettipalayam	गोबिचेट्टिपलयम	Erode	Erode	Tamil Nadu	Tamil Nadu	11.4550	77.4422	59523
11656337	Gopalasamudram	Gopalasamudram	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.6747	77.6379	10694
1270819	Gudalur	Gudalur	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.5207	76.4814	49535
1270820	Gudalur	Gudalur	Theni	Theni	Tamil Nadu	Tamil Nadu	9.6783	77.2495	47419
1270800	Gudiyatham	Gudiyatham	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9460	78.8738	93973
1270787	Guduvancheri	Guduvancheri	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.8452	80.0606	44098
1270718	Gummidipundi	Gummidipundi	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.4077	80.1088	18891
11680389	Hanumantanpatti	Hanumantanpatti	Theni	Theni	Tamil Nadu	Tamil Nadu	9.7858	77.3170	10619
1270265	Harur	Harur	Dharmapuri	Dharmapuri	Tamil Nadu	Tamil Nadu	12.0527	78.4802	25469
1269934	Hosur	Hosur	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.7365	77.8326	229528
11461238	Hulikal	Hulikal	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.3208	76.7733	12960
11461652	Idaiyarpalaiyam	Idaiyarpalaiyam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0394	76.9237	83908
11532691	Idangansalai	Idangansalai	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6272	77.9890	33245
1269819	Idappadi	Idappadi	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5862	77.8389	54823
11461756	Idigarai	Idigarai	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.1184	76.9690	8686
11520279	Iduvay	Iduvay	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.0789	77.2853	8006
1269796	Ilaiyankudi	Ilaiyankudi	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	9.6251	78.6243	24767
1269792	Ilampillai	Ilampillai	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6066	78.0068	11797
13494672	Ilanji	Ilanji	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	8.9604	77.2800	10282
1269782	Iluppur	Iluppur	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	10.5135	78.6236	14127
13494694	Inam Maniyachi	Inam Maniyachi	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	9.1706	77.8512	18258
9212569	Injambakkam	इन्जम्बक्कम	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.9162	80.2488	23346
1269690	Irugur	Irugur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0178	77.0628	25691
13494654	Jaffrabad	Jaffrabad	Tirupattur district	Tirupattur district	Tamil Nadu	Tamil Nadu	12.6905	78.6080	8121
1269607	Jagadapatnam	Jagadapatnam	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	9.9680	79.1901	6274
1269449	Jalakandapuram	जलकण्डापुरम	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6978	77.8730	16184
1268834	Jalarpet	Jalarpet	Tirupattur district	Tirupattur district	Tamil Nadu	Tamil Nadu	12.5702	78.5732	40959
13494699	Jalladiampet	Jalladiampet	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.9203	80.2081	19100
11522068	Jambai	Jambai	Erode	Erode	Tamil Nadu	Tamil Nadu	11.4678	77.6434	16522
1269102	Jayamkondacholapuram	Jayamkondacholapuram	Ariyalur	Ariyalur	Tamil Nadu	Tamil Nadu	11.2127	79.3637	33945
11333755	Jujuvadi	Jujuvadi	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.7679	77.7918	32474
1268708	Kadaiyam	Kadaiyam	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	8.8204	77.3729	5430
1268694	Kadambuttur	Kadambuttur	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.0976	79.8623	11235
13494669	Kadaparai	Kadaparai	Karur	Karur	Tamil Nadu	Tamil Nadu	10.9992	78.0823	9574
1268687	Kadattur	Kadattur	Dharmapuri	Dharmapuri	Tamil Nadu	Tamil Nadu	12.0861	78.2926	11382
11655500	Kadayal	Kadayal	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.4083	77.2657	21665
1268707	Kadayanallur	Kadayanallur	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	9.0728	77.3415	90364
11341323	Kadiganpalli	Kadiganpalli	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.5232	78.2086	22714
1268671	Kadiyampatti	Kadiyampatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.8720	78.0961	11390
1466019	Kaikalapettai	Kaikalapettai	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	13.0219	80.1206	23910
13494666	Kailasagiri	Kailasagiri	Tirupattur district	Tirupattur district	Tamil Nadu	Tamil Nadu	12.8358	78.7122	9421
1466056	Kakalur	Kakalur	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.1394	79.9287	14528
1268495	Kalakkadu	Kalakkadu	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.5138	77.5494	30921
11682544	Kalappanayakkanpatti	Kalappanayakkanpatti	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.3284	78.2444	10831
11488244	Kalappatti	Kalappatti	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0794	77.0371	39586
1268449	Kalavai	Kalavai	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.7703	79.4200	10057
13494702	Kalinjur	Kalinjur	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9534	79.1337	19828
11663257	Kallakkudi	Kallakkudi	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.9768	78.9513	11604
1268376	Kallakkurichchi	Kallakkurichchi	Kallakurichi district	Kallakurichi district	Tamil Nadu	Tamil Nadu	11.7404	78.9590	40449
12165956	Kallakurichi	Kallakurichi	Kallakurichi district	Kallakurichi district	Tamil Nadu	Tamil Nadu	11.7338	78.9592	1682687
1465881	Kallamchavadi	Kallamchavadi	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.9531	80.1308	30702
1268360	Kallidaikurichi	Kallidaikurichi	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.6859	77.4659	26398
13494698	Kallukuttam	Kallukuttam	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1887	77.2878	19093
1268355	Kallupatti	Kallupatti	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.7167	77.8667	10762
13494624	Kalparapatti	Kalparapatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5846	78.0272	5046
1268310	Kalugumalai	Kalugumalai	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	9.1494	77.7057	15423
11680524	Kamayakkavundanpatti	Kamayakkavundanpatti	Theni	Theni	Tamil Nadu	Tamil Nadu	9.7386	77.3200	16134
7646160	Kambainallur	Kambainallur	Dharmapuri	Dharmapuri	Tamil Nadu	Tamil Nadu	12.2066	78.3172	12194
11678976	Kammivapettai	Kammivapettai	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.7530	79.7457	18745
1268202	Kamuthi	Kamuthi	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.4073	78.3734	14754""",
        """1268197	Kanadukattan	Kanadukattan	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	10.1721	78.7793	5275
1268159	Kanchipuram	कांचिपुरम	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.8352	79.7001	221715
8442574	Kandanur	Kandanur	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	10.1037	78.8254	7696
11185518	Kandanvilai	Kandanvilai	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2068	77.3281	7401
1268095	Kangayam	Kangayam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.0060	77.5609	32147
13494687	Kangeyanallur	Kangeyanallur	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9508	79.1506	15177
1268052	Kaniyambadi	Kaniyambadi	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.8118	79.1340	9597
11488264	Kaniyur	Kaniyur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0930	77.1560	12011
11522268	Kanjikkovil	Kanjikkovil	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3689	77.5962	11294
11185520	Kannamangalam	Kannamangalam	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.7521	79.1478	7399
11557957	Kannampalaiyam	Kannampalaiyam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9954	77.0990	15868
11664532	Kannanendal	Kannanendal	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9649	78.1416	31095
11682149	Kannankurichchi	Kannankurichchi	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6969	78.1794	19765
11655542	Kannanur	Kannanur	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2793	77.2922	7747
11677743	Kannivadi	Kannivadi	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.3794	77.8303	10369
1268008	Kanniyakumari	Kanniyakumari	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.0901	77.5384	22453
11655282	Kappiyara	Kappiyara	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2466	77.2617	15998
11664552	Karadipatti	Karadipatti	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9181	78.0239	7289
1267885	Karaikkudi	Karaikkudi	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	10.0662	78.7678	181851
11520363	Karaippudur	Karaippudur	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.0567	77.3061	28602
11488318	Karaivalimadappur	Karaivalimadappur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0675	77.1593	5626
1267869	Karamadai	Karamadai	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.2406	76.9601	35166
1267867	Karambakkudi	Karambakkudi	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	10.4587	79.1410	14626
1267745	Kariapatti	Kariapatti	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.6751	78.0999	18191
1267760	Karimangalam	Karimangalam	Dharmapuri	Dharmapuri	Tamil Nadu	Tamil Nadu	12.3087	78.2033	13511
8224696	Karingal	Karingal	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2363	77.2426	16691
13494634	Karugampattur	Karugampattur	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9262	79.1055	6343
11682016	Karukkalvadi	Karukkalvadi	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6714	78.0126	12052
11522389	Karumandi Chellipalaiyam	Karumandi Chellipalaiyam	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3019	77.5860	23868
1267661	Karumattampatti	Karumattampatti	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.1093	77.1820	35062
1267660	Karumbakkam	Karumbakkam	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.7020	80.0911	11992
1267653	Karunguli	Karunguli	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.5333	79.9039	12485
11682010	Karuppur	Karuppur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.7171	78.0924	13967
1267648	Karur	करुर	Karur	Karur	Tamil Nadu	Tamil Nadu	10.9577	78.0810	234191
11519486	Kasipalaiyam	Kasipalaiyam	Erode	Erode	Tamil Nadu	Tamil Nadu	11.4558	77.3314	9093
11522316	Kasipalaiyam	Kasipalaiyam	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3198	77.7097	73425
1267456	Katpadi	Katpadi	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9695	79.1455	38833
11655528	Kattatturai	Kattatturai	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2849	77.2755	17271
13494657	Kattimancode	Kattimancode	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1905	77.3526	8541
1267433	Kattivakkam	Kattivakkam	Chennai	Chennai	Tamil Nadu	Tamil Nadu	13.2167	80.3167	36617
1466008	Kattrivedu	Kattrivedu	Chennai	Chennai	Tamil Nadu	Tamil Nadu	13.1378	80.2044	7580
8223971	Kattumannarkoil	कत्तुमन्नरकोइल	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.2763	79.5578	27294
1267428	Kattupputtur	Kattupputtur	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.9939	78.2193	11040
1465873	Kavanur	Kavanur	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.9962	80.0751	54986
1267387	Kaveripak	Kaveripak	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.9085	79.4622	14583
1267385	Kaveripatnam	Kaveripatnam	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.4219	78.2188	15006
11532781	Kavundaneri	Kavundaneri	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5737	77.9802	8485
11520166	Kavundanpalaiyam	Kavundanpalaiyam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1625	77.2623	9192
1267361	Kayalpattinam	कयल्पट्टिनम	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.5714	78.1199	40588
1267357	Kayattar	Kayattar	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.9483	77.7742	10400
11185616	Keeramangalam	Keeramangalam	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	10.2863	79.0989	9357
13494690	Keezhkulam	Keezhkulam	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2307	77.1863	17327
1267331	Kelamangalam	केलमंगलम	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.6031	77.8519	13321
11519433	Kempanayakkanpalaiyam	Kempanayakkanpalaiyam	Erode	Erode	Tamil Nadu	Tamil Nadu	11.5310	77.3014	11103
11460573	Kerkandi	Kerkandi	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.3678	76.7458	23229
1275768	Kil Bhuvanagiri	Kil Bhuvanagiri	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.4422	79.6476	21956
13494633	Kila Ambur	Kila Ambur	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	8.7610	77.4009	6233
1252646	Kilakarai	कीलाकाराई	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.2318	78.7854	38355
13494636	Kilampadi	Kilampadi	Erode	Erode	Tamil Nadu	Tamil Nadu	11.2040	77.8427	6422
13494707	Kilapavoor	Kilapavoor	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	8.9086	77.4311	22231
11460329	Kilkunda	Kilkunda	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.2632	76.6542	8886
11681445	Killai	Killai	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.4493	79.7668	13608
11444905	Kilpuduppakkam	Kilpuduppakkam	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.6798	79.5452	6912
11348784	Kilvayattanankuppam	Kilvayattanankuppam	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9555	78.9869	5321
1266540	Kilvelur	किल्भेलुर	Nagapattinam	Nagapattinam	Tamil Nadu	Tamil Nadu	10.7672	79.7419	8272
1266532	Kinattukkadavu	Kinattukkadavu	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.8225	77.0196	8653
1266512	Kiranur	Kiranur	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.5939	77.5032	6487
1266513	Kiranur	Kiranur	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	10.5699	78.7868	11667
11684152	Kirippatti	Kirippatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5357	78.4897	10208
1266425	Kodaikanal	Kodaikanal	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.2393	77.4893	36501
1265799	Kodavasal	Kodavasal	Thiruvarur	Thiruvarur	Tamil Nadu	Tamil Nadu	10.8616	79.4797	14639
11654647	Kodikkulam	Kodikkulam	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.6493	77.5860	12713
11421456	Kodivalasa	Kodivalasa	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.2547	79.4249	9024
1266387	Kodumudi	कोडुमुडी	Erode	Erode	Tamil Nadu	Tamil Nadu	11.0775	77.8836	13225
11519623	Kolappalur	Kolappalur	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3791	77.4293	9607
13494718	Kollancode	Kollancode	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2890	77.1080	38385
13494665	Kollankoil	Kollankoil	Erode	Erode	Tamil Nadu	Tamil Nadu	11.1281	77.7436	9196
11456498	Kollivayal	Kollivayal	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.4998	76.4815	21943
1266240	Kombai	Kombai	Theni	Theni	Tamil Nadu	Tamil Nadu	9.8475	77.2960	15960
11185658	Kondalampatti	Kondalampatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6345	78.1237	20318
11682152	Kondamanayakkanpatti	Kondamanayakkanpatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.7103	78.1770	6892
11348644	Kondasamudram	Kondasamudram	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9455	78.8788	21335
11683678	Kondichettippatti	Kondichettippatti	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.2007	78.1634	10300
11678871	Kondur	Kondur	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.7540	79.7045	12506
1266189	Konganapuram	Konganapuram	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5710	77.9004	9286
12218081	Koonimedu	Koonimedu	Villupuram	Villupuram	Tamil Nadu	Tamil Nadu	12.0852	79.8893	7528
1265400	Koothanallur	कूतानल्लूर	Thiruvarur	Thiruvarur	Tamil Nadu	Tamil Nadu	10.7199	79.5157	25423
11185663	Koothappar	Koothappar	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.7971	78.7923	15943
1266144	Koradacheri	कोरडाचेरी	Thiruvarur	Thiruvarur	Tamil Nadu	Tamil Nadu	10.7702	79.4916	6450
1266038	Kotagiri	कोटागिरी	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.4207	76.8603	28848
13494691	Kothanallur	Kothanallur	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2791	77.3096	17662
11446369	Kottaikadu	Kottaikadu	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.2556	79.9823	28172
11682005	Kottaikavundanpatti	Kottaikavundanpatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.7196	78.0685	7891
11679803	Kottaikuppam	Kottaikuppam	Villupuram	Villupuram	Tamil Nadu	Tamil Nadu	11.9613	79.8392	31726
1265933	Kottaiyur	Kottaiyur	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	10.1096	78.7956	14766
11656724	Kottaram	Kottaram	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1188	77.5243	11055
8224699	Kottur	Kottur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.5365	76.9803	26627
11563023	Kovilpalaiyam	Kovilpalaiyam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.7384	77.0346	5025
11519436	Kovilpalaiyampudur	Kovilpalaiyampudur	Erode	Erode	Tamil Nadu	Tamil Nadu	11.5077	77.3629	12044
1265891	Kovilpatti	कोभिलपट्टी	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	9.1717	77.8699	95057
1265863	Krishnagiri	कृष्णगिरि	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.5192	78.2138	71323
8223964	Krishnarayapuram	Krishnarayapuram	Karur	Karur	Tamil Nadu	Tamil Nadu	10.9563	78.2831	10792
13494683	Krishnasamudram	Krishnasamudram	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.7864	78.8002	13146
13494679	Kuhalur	Kuhalur	Erode	Erode	Tamil Nadu	Tamil Nadu	11.4338	77.4960	11753
11680426	Kujjanur	Kujjanur	Theni	Theni	Tamil Nadu	Tamil Nadu	9.8743	77.3747	7024
13494647	Kulappuram	Kulappuram	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3219	77.1489	7677
1265742	Kulasegaram	Kulasegaram	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3632	77.2978	17267
11660715	Kulattuppalaiyam	Kulattuppalaiyam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	10.7613	77.5842	17819
1265739	Kulattur	Kulattur	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.7052	78.5507	11083
1265740	Kulattur	Kulattur	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	9.0032	78.1928	10632
11556450	Kulattur	Kulattur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.8486	77.7512	12748
1265723	Kulittalai	Kulittalai	Karur	Karur	Tamil Nadu	Tamil Nadu	10.9349	78.4125	27910
1465872	Kullattur	Kullattur	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.9419	80.1947	27374
13494628	Kullursandai	Kullursandai	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.5431	77.9806	5383
13494684	Kumaragiri	Kumaragiri	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.7452	78.0522	13344
1265697	Kumaralingam	Kumaralingam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	10.4894	77.3499	13642
11519456	Kumarapalaiyam	Kumarapalaiyam	Erode	Erode	Tamil Nadu	Tamil Nadu	11.5021	77.2555	15706
8223943	Kumarapalayam	Kumarapalayam	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.4450	77.7110	195071
11655591	Kumarapuram	Kumarapuram	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2922	77.3214	14728
1265683	Kumbakonam	कुंभकोणम	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.9621	79.3912	167155
11500547	Kuniyamuttur	Kuniyamuttur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9638	76.9525	95924
11532741	Kunjanpalaiyam	Kunjanpalaiyam	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5863	77.8011	14834
1265577	Kunnattur	Kunnattur	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.3478	78.5105	7326
1265578	Kunnattur	कुन्नाथुर	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.2728	77.4107	8774
11500546	Kurichchi	Kurichchi	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9609	76.9738	123667
1265504	Kurinjippadi	Kurinjippadi	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.5503	79.5907	39514
11532576	Kurukkuppatti	Kurukkuppatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6937	77.9809	5037
11685951	Kurumbalur	Kurumbalur	Perambalur	Perambalur	Tamil Nadu	Tamil Nadu	11.2360	78.8005	12420
11522095	Kuruppanayakkanpalaiyam	Kuruppanayakkanpalaiyam	Erode	Erode	Tamil Nadu	Tamil Nadu	11.4645	77.6941	7484
11683710	Kusavampatti	Kusavampatti	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.2192	78.1808	10356
1265402	Kuthalam	Kuthalam	Mayiladuthurai district	Mayiladuthurai district	Tamil Nadu	Tamil Nadu	11.0743	79.5622	16125
1265399	Kuttankuli	Kuttankuli	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.2174	77.7811	5118
1265387	Kuzhithurai	Kuzhithurai	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3179	77.1919	21307
11677244	Labbaikkudikkadu	Labbaikkudikkadu	Perambalur	Perambalur	Tamil Nadu	Tamil Nadu	11.3922	79.0217	11891
11519512	Lakkampatti	Lakkampatti	Erode	Erode	Tamil Nadu	Tamil Nadu	11.4461	77.4119	11716
11678671	Lakshminarayanapuram	Lakshminarayanapuram	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.7914	79.5555	12648
1265163	Lalgudi	लालगुडी	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.8742	78.8194	23740
11679084	Lalpettai	Lalpettai	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.3009	79.5561	16561
1465910	Madambakkam	Madambakkam	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.8525	80.0467	17058
1264602	Madattukkulam	Madattukkulam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	10.5587	77.3660	20620
1465594	Madhavaram	मदावरम	Chennai	Chennai	Tamil Nadu	Tamil Nadu	13.1482	80.2314	119105
1465825	Madipakkam	मदिप्पक्कम	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.9623	80.1986	35752
1264524	Madukkarai	मदुकरै	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9057	76.9634	30357
1264523	Madukkur	Madukkur	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.4810	79.3994	16266
1264521	Madurai	मदुरई	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9190	78.1195	1465625
1465621	Maduraivayal	Maduraivayal	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.0631	80.1719	19208
1264520	Madurantakam	Madurantakam	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.5117	79.8849	30796
9972727	Maduravoyal	मदुरभोयल	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.0675	80.1632	86195
1263997	Mahabalipuram	Mahabalipuram	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.6209	80.1933	15172
11563092	Makkinayakkinpatti	Makkinayakkinpatti	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.6450	77.0294	8134""",
        """11557982	Malaimachchampatti	Malaimachchampatti	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9058	77.0050	12936
13494649	Malayadi	Malayadi	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3609	77.1795	7812
11664882	Mallankinar	Mallankinar	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.5982	78.0558	12986
1264050	Mallapuram	Mallapuram	Dharmapuri	Dharmapuri	Tamil Nadu	Tamil Nadu	11.9823	78.2480	12705
1264047	Mallasamudram	Mallasamudram	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.4933	78.0312	18820
1264041	Mallur	Mallur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5442	78.1408	10524
13494697	Mamsapuram	Mamsapuram	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.4996	77.5879	18635
1263968	Manali	Manali	Chennai	Chennai	Tamil Nadu	Tamil Nadu	13.1667	80.2667	35248
1263966	Manalurpettai	Manalurpettai	Kallakurichi district	Kallakurichi district	Tamil Nadu	Tamil Nadu	12.0079	79.0918	8523
1263965	Manamadurai	मनमदुराय	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	9.6732	78.4710	32257
11679542	Manamodu	Manamodu	Mayiladuthurai district	Mayiladuthurai district	Tamil Nadu	Tamil Nadu	11.1965	79.5953	9017
11185817	Manapakkam	Manapakkam	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	13.0158	80.1761	13344
1465624	Manappakkam	Manappakkam	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	13.0108	80.1686	8851
1263952	Manapparai	Manapparai	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.6077	78.4258	40510
1263942	Manavalakurichi	Manavalakurichi	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1478	77.3055	10969
11655722	Mandakad	Mandakad	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1611	77.2795	13317
1263900	Mandapam	Mandapam	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.2757	79.1236	18427
1263794	Mangalam	Mangalam	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.6368	79.2806	9278
1263795	Mangalam	Mangalam	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	9.7647	78.6404	11379
11520272	Mangalam	Mangalam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1005	77.2712	17699
11520355	Manikkapuram	Manikkapuram	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.0247	77.2754	6215
13494674	Manimutharu	Manimutharu	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.6577	77.4139	11323
13494623	Manjakollai	Manjakollai	Nagapattinam	Nagapattinam	Tamil Nadu	Tamil Nadu	10.7555	79.8204	5040
11185822	Manjalumoodu	Manjalumoodu	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3745	77.2222	6840
11461187	Manjathala	Manjathala	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.3624	76.7789	14383
8223924	Mannachanallur	Mannachanallur	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.9099	78.6993	25931
11520308	Mannarai	Mannarai	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1172	77.3726	17261
1263659	Mannargudi	मन्नर्गुडी	Thiruvarur	Thiruvarur	Tamil Nadu	Tamil Nadu	10.6663	79.4506	66999
13494720	Mappilaiurani	Mappilaiurani	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.8359	78.1352	40035
13494723	Maraimalainagar	Maraimalainagar	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.7978	80.0250	81872
1263564	Marakkanam	Marakkanam	Villupuram	Villupuram	Tamil Nadu	Tamil Nadu	12.1921	79.9419	22034
1263557	Marandahalli	Marandahalli	Dharmapuri	Dharmapuri	Tamil Nadu	Tamil Nadu	12.3883	78.0032	12451
11680399	Markkayankottai	Markkayankottai	Theni	Theni	Tamil Nadu	Tamil Nadu	9.8526	77.3603	6135
11185837	Marthandam	Marthandam	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3081	77.2214	20938
11658948	Marudur	Marudur	Karur	Karur	Tamil Nadu	Tamil Nadu	10.9160	78.4509	10925
11656708	Marungur	Marungur	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1721	77.5037	11236
11682169	Masinayakkanpatti	Masinayakkanpatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6674	78.2283	9098
1263418	Masinigudi	Masinigudi	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.5683	76.6409	9642
13494715	Mathur	Mathur	Chennai	Chennai	Tamil Nadu	Tamil Nadu	13.1710	80.2476	27674
1263329	Mattigiri	Mattigiri	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.6980	77.8083	23129
1263324	Mattur	Mattur	Ariyalur	Ariyalur	Tamil Nadu	Tamil Nadu	11.3215	79.2024	5605
11656716	Mayiladi	Mayiladi	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1550	77.5056	10070
1263247	Mayiladuthurai	मयिलदुथुराय	Mayiladuthurai district	Mayiladuthurai district	Tamil Nadu	Tamil Nadu	11.1035	79.6550	86660
8442536	Mechcheri	Mechcheri	Salem	Salem	Tamil Nadu	Tamil Nadu	11.8341	77.9439	25676
1465870	Meddappakkam	Meddappakkam	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.9166	80.1938	45356
9972728	Meenambakkam	Meenambakkam	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.9846	80.1747	24334
11678855	Mel Pattambakkam	Mel Pattambakkam	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.7882	79.6284	6887
11656323	Mel Seval	Mel Seval	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.6722	77.6147	8435
11664489	Melmadai	Melmadai	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9264	78.1503	43797
1466080	Melpedu	Melpedu	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.1564	80.0414	5743
1263151	Melur	Melur	Madurai	Madurai	Tamil Nadu	Tamil Nadu	10.0324	78.3393	40017
13494701	Methukummal	Methukummal	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3075	77.1521	19417
13494625	Mettamalai	Mettamalai	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.3955	77.8946	5175
1263103	Mettupalayam	मेट्टुपालयम	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.2997	76.9348	69213
1263104	Mettuppalaiyam	Mettuppalaiyam	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	11.1681	78.4494	9587
11522025	Mettuppalaiyam	Mettuppalaiyam	Erode	Erode	Tamil Nadu	Tamil Nadu	11.4503	77.5682	9109
1263101	Mettur	Mettur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.7880	77.8008	56743
11655283	Midalam	Midalam	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2216	77.2617	8625
11607293	Milattur	Milattur	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.8576	79.2394	8131
13494721	Milavittan	Milavittan	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.8193	78.0909	45863
11677704	Minakshinayakkanpatti	Minakshinayakkanpatti	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.3759	77.9570	6182
11680411	Minakshipuram	Minakshipuram	Theni	Theni	Tamil Nadu	Tamil Nadu	9.9908	77.3709	7846
1263034	Minjur	Minjur	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.2795	80.2582	28337
11683818	Minnampalli	Minnampalli	Karur	Karur	Tamil Nadu	Tamil Nadu	11.0005	78.1180	9031
11557324	Modakkurichchi	Modakkurichchi	Erode	Erode	Tamil Nadu	Tamil Nadu	11.2329	77.7794	9907
1262905	Mohanur	Mohanur	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.0594	78.1397	14315
11445630	Molasur	Molasur	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.9387	79.8838	8887
11488210	Moparipalaiyam	Moparipalaiyam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.1332	77.1470	10923
11520215	Morattuppalaiyam	Morattuppalaiyam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1606	77.4091	5798
1262648	Mudukulathur	मुदुकुलातूर	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.3417	78.5139	14789
1465623	Mugalivakkam	Mugalivakkam	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	13.0205	80.1653	25117
11522734	Mukasi Pidariyur	Mukasi Pidariyur	Erode	Erode	Tamil Nadu	Tamil Nadu	11.1955	77.6027	14143
11656198	Mukkudal	Mukkudal	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.7431	77.5225	14983
11333780	Mukondapalli	Mukondapalli	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.7514	77.8017	39245
1262572	Mulaikkaraippatti	Mulaikkaraippatti	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.5454	77.7679	11112
11655540	Mulakumud	Mulakumud	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2681	77.2860	19538
1262567	Mulanur	Mulanur	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	10.7943	77.7115	15223
11520292	Murugampalaiyam	Murugampalaiyam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.0806	77.3238	26349
1262380	Musiri	Musiri	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.9530	78.4443	30209
1262346	Muthupet	Muthupet	Thiruvarur	Thiruvarur	Tamil Nadu	Tamil Nadu	10.3950	79.4935	21722
11520318	Muttanampalaiyam	Muttanampalaiyam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.0845	77.3969	26014
11676045	Muttayyapuram	Muttayyapuram	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.7498	78.1311	32494
11488311	Muttukavundanpudur	Muttukavundanpudur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0498	77.1151	10259
1262344	Muttur	Muttur	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.0464	77.7363	13212
13494651	Muzhucode	Muzhucode	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3619	77.2281	8000
8224730	Nachiyar Koil	Nachiyar Koil	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.9195	79.4459	7505
13494659	Nadaikavu	Nadaikavu	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2915	77.1479	8727
1262284	Naduvattam	Naduvattam	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.4808	76.5436	11674
11662451	Nagamangalam	Nagamangalam	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.7061	78.6190	5785
1262260	Nagapattinam	Nagapattinam	Nagapattinam	Nagapattinam	Tamil Nadu	Tamil Nadu	10.7638	79.8431	102905
1262204	Nagercoil	Nagercoil	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1790	77.4323	224849
11345015	Nagojanahalli	Nagojanahalli	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.3570	78.2886	9953
1466010	Nalambur	Nalambur	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.0867	80.1703	21973
11682028	Nallakavundanpalaiyam	Nallakavundanpalaiyam	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5923	78.0137	7796
11655747	Nallavila	Nallavila	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2055	77.3444	16138
11683699	Nallippalaiyam	Nallippalaiyam	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.2388	78.1495	5078
13494693	Nalloor	Nalloor	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3064	77.2240	17989
11520454	Nallur	Nallur	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1003	77.3914	70115
11655993	Nallur	Nallur	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	8.8705	77.5171	7828
1262040	Namagiripettai	Namagiripettai	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.4551	78.2682	22098
1262039	Namakkal	Namakkal	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.2213	78.1652	55997
1262034	Nambiyur	Nambiyur	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3581	77.3212	16379
1262032	Nambutalai	Nambutalai	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.7277	79.0071	7914
1465879	Nandambakkam	Nandambakkam	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.9779	80.0678	8540
1261915	Nangavalli	Nangavalli	Salem	Salem	Tamil Nadu	Tamil Nadu	11.7619	77.8909	10809
11661969	Nangavaram	Nangavaram	Karur	Karur	Tamil Nadu	Tamil Nadu	10.8692	78.5392	17629
1261911	Nanguneri	Nanguneri	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.4933	77.6581	6969
11607796	Nanjikkottai	Nanjikkottai	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.7293	79.1424	32689
1261906	Nannilam	Nannilam	Thiruvarur	Thiruvarur	Tamil Nadu	Tamil Nadu	10.8793	79.6106	12618
11656142	Naranammalpuram	Naranammalpuram	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.7599	77.7399	17094
13494677	Naranapuram	Naranapuram	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.4505	77.8352	11665
11203608	Narasimhanaickenpalayam	Narasimhanaickenpalayam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.1173	76.9363	17858
11664429	Narasingam	Narasingam	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9658	78.1833	5971
11685075	Narasingapuram	Narasingapuram	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6038	78.5778	23084
1261835	Naravarikuppam	Naravarikuppam	Chennai	Chennai	Tamil Nadu	Tamil Nadu	13.1913	80.1847	20946
11522284	Nasiyanur	Nasiyanur	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3381	77.6408	10970
1261705	Natham	Natham	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.2278	78.2297	23660
13494661	Nathampannai	Nathampannai	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	10.4093	78.7918	8915
13494646	Nattalam	Nattalam	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2796	77.2345	7674
11442994	Nattappettai	Nattappettai	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.8187	79.7493	19883
11345687	Nattarampalli	Nattarampalli	Tirupattur district	Tirupattur district	Tamil Nadu	Tamil Nadu	12.5920	78.5116	10390
1261704	Nattarasankottai	Nattarasankottai	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	9.8690	78.5530	5920
11663478	Navalpattu	Navalpattu	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.7505	78.7763	16788
1465855	Navalur	Navalur	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.8448	80.2265	7610
11664530	Nayanakulam	Nayanakulam	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9611	78.1372	23284
13494658	Nazarathpettai	Nazarathpettai	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.0469	80.0798	8660
1261564	Nazareth	Nazareth	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.5610	77.9721	16584
1261444	Needamangalam	नीडामंगलम	Thiruvarur	Thiruvarur	Tamil Nadu	Tamil Nadu	10.7738	79.4188	9336
13494688	Neelagiri	Neelagiri	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.7594	79.0934	16197
9212568	Neelankarai	नीलंकरई	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.9495	80.2592	76600
1261532	Nellikkuppam	Nellikkuppam	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.7755	79.6702	46678
11442819	Nemili	Nemili	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.9783	79.6172	10806
1261506	Nerinjippettai	Nerinjippettai	Erode	Erode	Tamil Nadu	Tamil Nadu	11.6543	77.7586	6791
1466012	Nerkunram	Nerkunram	Chennai	Chennai	Tamil Nadu	Tamil Nadu	13.0619	80.2094	59790
11520202	Nerupperichchal	Nerupperichchal	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1610	77.3740	53579
11583642	Neykkarappatti	Neykkarappatti	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.4489	77.4627	11753
11682087	Neykkarappatti	Neykkarappatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6225	78.1058	12090
1261476	Neykuppai	Neykuppai	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	10.2214	78.5360	7165
1261473	Neyveli	Neyveli	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.6088	79.4994	179150
1261469	Neyyur	Neyyur	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1983	77.3038	12917
11664611	Nilaiyur	Nilaiyur	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.8572	78.0598	14684
1261401	Nilakottai	Nilakottai	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.1650	77.8502	22197
11488307	Nilambur	Nilambur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0590	77.0838	8382
11680475	Odaipatti	Odaipatti	Theni	Theni	Tamil Nadu	Tamil Nadu	9.8323	77.4433	13892
11484461	Odaiyakulam	Odaiyakulam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.5679	76.9105	13370
8223974	Oddanchathiram	Oddanchathiram	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.4801	77.7498	30064
1261076	Odugattur	Odugattur	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.7679	78.8830	8998
11521070	Olagadam	Olagadam	Erode	Erode	Tamil Nadu	Tamil Nadu	11.5656	77.6428	9958
1261049	Omalur	Omalur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.7410	78.0456	16279
1253993	Ooty	उदगमंदलम	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.4134	76.6952	233426""",
        """1261034	Orathanadu	Orathanadu	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.6232	79.2549	10247
11442961	Orikkai	Orikkai	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.8016	79.7111	12638
11500562	Ottaikkalmantapam	Ottaikkalmantapam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.8827	76.9943	12207
11664459	Ottakkadai	Ottakkadai	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9580	78.1886	15152
11522870	Ottapparai	Ottapparai	Erode	Erode	Tamil Nadu	Tamil Nadu	11.1783	77.5812	9493
11664563	Ottappatti	Ottappatti	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.8960	78.0896	9016
1261001	Ovari Paravarnattam	Ovari Paravarnattam	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.2774	77.8915	5694
13494642	P. J. Cholapuram	P. J. Cholapuram	Karur	Karur	Tamil Nadu	Tamil Nadu	10.9057	78.2792	7484
11345757	Pachchal	Pachchal	Tirupattur district	Tirupattur district	Tamil Nadu	Tamil Nadu	12.5112	78.5552	16789
13494710	Pacode	Pacode	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3352	77.2136	24050
11556854	Padaivedu	Padaivedu	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.4401	77.8089	10451
1260925	Padiyanallur	Padiyanallur	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.2004	80.1761	23819
1260918	Padmanabhapuram	Padmanabhapuram	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2446	77.3258	21342
13494708	Painkulam	Painkulam	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2602	77.1740	23630
11441900	Paiyur	Paiyur	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.6707	79.3024	7555
11657965	Palaiyam	Palaiyam	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.7256	78.1354	15336
11664942	Palaiyampatti	Palaiyampatti	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.5392	78.0984	18576
1260793	Palakkodu	Palakkodu	Dharmapuri	Dharmapuri	Tamil Nadu	Tamil Nadu	12.3070	78.0702	20959
1260786	Palamedu	Palamedu	Madurai	Madurai	Tamil Nadu	Tamil Nadu	10.1050	78.1134	10493
11520026	Palangarai	Palangarai	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1978	77.3058	17248
1260671	Palani	पलनी	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.4503	77.5209	70467
11680459	Palanisettipatti	Palanisettipatti	Theni	Theni	Tamil Nadu	Tamil Nadu	9.9998	77.4641	14879
13494696	Palappallam	Palappallam	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2095	77.2476	18589
13494706	Palavansathu	Palavansathu	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.8931	79.1345	22176
1260697	Palladam	Palladam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	10.9917	77.2863	42225
11557956	Pallappalaiyam	Pallappalaiyam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9951	77.0845	11910
1260694	Pallappatti	Pallappatti	Karur	Karur	Tamil Nadu	Tamil Nadu	10.7206	77.8795	30624
1260693	Pallattur	Pallattur	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	10.1461	78.8031	9580
1260692	Pallavaram	Pallavaram	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.9680	80.1502	233984
9972729	Pallikaranai	Pallikaranai	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.9377	80.2153	43493
1260685	Pallikonda	Pallikonda	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9052	78.9427	23067
8223942	Pallipalayam	Pallipalayam	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.3652	77.7623	40140
1260683	Pallipattu	Pallipattu	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.3386	79.4449	8912
11679300	Pallippadai	Pallippadai	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.4096	79.7074	6369
1260681	Pallippatti	Pallippatti	Dharmapuri	Dharmapuri	Tamil Nadu	Tamil Nadu	11.9399	78.4016	26492
13494638	Paloor	Paloor	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2427	77.2365	6818
13494695	Palugal	Palugal	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3536	77.1859	18276
1260628	Pamban	Pamban	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.2790	79.2109	30926
8199408	Panaikulam	Panaikulam	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.3757	78.9540	6980
1260609	Panakkudi	Panakkudi	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.3220	77.5771	29895
11682181	Panamarattuppatti	Panamarattuppatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5620	78.1649	9368
1260603	Panapakkam	Panapakkam	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.9210	79.5663	11536
11557714	Pandamangalam	Pandamangalam	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.1033	77.9670	7259
13494686	Pandavarmangalam	Pandavarmangalam	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	9.1533	77.8817	14954
8223977	Pannaikadu	Pannaikadu	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.2793	77.6285	8731
11680352	Pannaipuram	Pannaipuram	Theni	Theni	Tamil Nadu	Tamil Nadu	9.8658	77.2836	9323
11680715	Panpuli	Panpuli	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	9.0214	77.2502	9313
1260448	Panruti	Panruti	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.7766	79.5527	60323
1260417	Papanasam	Papanasam	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.9269	79.2706	17548
1260410	Papireddippatti	Papireddippatti	Dharmapuri	Dharmapuri	Tamil Nadu	Tamil Nadu	11.9177	78.3687	9369
11662007	Pappakurichchi	Pappakurichchi	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.8137	78.7481	24023
1260407	Papparapatti	पाप्पारट्टी	Dharmapuri	Dharmapuri	Tamil Nadu	Tamil Nadu	12.2209	78.0592	12174
1260387	Paramagudi	Paramagudi	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.5463	78.5907	95579
12501142	Paramathi Velur	Paramathi Velur	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.1916	77.9563	25012
1260385	Paramati	Paramati	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.1544	78.0213	11986
8223969	Parangipettai	Parangipettai	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.4912	79.7605	25541
1260363	Parassala	Parassala	Tamil Nadu	Tamil Nadu	Tamil Nadu	Tamil Nadu	8.3387	77.1542	34096
11184590	Paravai	Paravai	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9645	78.0667	20042
1260229	Partibanur	Partibanur	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.5855	78.4545	8232
11656271	Pattamadai	Pattamadai	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.6726	77.5845	16625
11557951	Pattanam	Pattanam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9808	77.0542	9196
11682486	Pattanam	Pattanam	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.4728	78.2109	8912
1260040	Pattukkottai	पट्टुक्कोटै	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.4236	79.3195	73135
13494644	Pavali	Pavali	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.6023	77.9213	7622
1465889	Pedappai	Pedappai	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.8854	80.0220	14063
1259965	Peddanayakkanpalaiyam	Peddanayakkanpalaiyam	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6510	78.5087	17678
10790095	Peddikuppam	Peddikuppam	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.4410	80.1218	8044
1259917	Pennadam	Pennadam	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.4039	79.2416	19494
1259916	Pennagaram	Pennagaram	Dharmapuri	Dharmapuri	Tamil Nadu	Tamil Nadu	12.1343	77.8953	17480
1259914	Pennathur	Pennathur	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.2468	79.2259	13718
13494667	Pennathur	Pennathur	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.8466	79.1108	9425
1259898	Peraiyur	Peraiyur	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.7358	77.7896	10394
11621019	Peralam	Peralam	Thiruvarur	Thiruvarur	Tamil Nadu	Tamil Nadu	10.9628	79.6608	6149
1259896	Perambalur	पेरम्बलूरु	Perambalur	Perambalur	Tamil Nadu	Tamil Nadu	11.2333	78.8833	49648
1259893	Peranamallur	Peranamallur	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.5705	79.4333	5801
1259892	Peranampattu	Peranampattu	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9343	78.7189	51271
1259890	Peravurani	Peravurani	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.2904	79.2016	22084
11522307	Periya Semur	Periya Semur	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3609	77.6895	55282
11601667	Periyakkurichchi	Periyakkurichchi	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.5400	79.4894	7599
11519470	Periyakoduveri	Periyakoduveri	Erode	Erode	Tamil Nadu	Tamil Nadu	11.4778	77.2990	12330
1259879	Periyakulam	Periyakulam	Theni	Theni	Tamil Nadu	Tamil Nadu	10.1227	77.5437	42976
1259878	Periyanayakkanpalaiyam	Periyanayakkanpalaiyam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.1525	76.9516	25930
1259877	Periyanegamam	Periyanegamam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.7432	77.1030	7913
1259875	Periyapatti	पेरियपट्टी	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	10.7581	77.2709	10647
11683679	Periyapatti	Periyapatti	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.2052	78.1512	15690
7290222	Periyapattinam	Periyapattinam	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.2726	78.9023	9730
13494630	Perumagalur	Perumagalur	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.1978	79.1917	5604
1259863	Perumanallur	Perumanallur	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.2050	77.3589	7356
11439176	Perumbakkam	Perumbakkam	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.0395	79.8133	6462
11604584	Perumpandi	Perumpandi	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.9687	79.3744	8620
1259855	Perundurai	Perundurai	Erode	Erode	Tamil Nadu	Tamil Nadu	11.2756	77.5879	24930
11657174	Perungulam	Perungulam	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.6413	77.9985	7203
1465899	Perunkalattu	Perunkalattu	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.9182	80.0824	37342
1259853	Perur	Perur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9752	76.9129	8341
11655778	Peruvila	Peruvila	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1855	77.3961	6090
11522256	Pettampalaiyam	Pettampalaiyam	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3499	77.5706	7152
11682456	Pillanallur	Pillanallur	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.4322	78.1334	11181
11421465	Podaturpet	Podaturpet	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.2817	79.4854	35000
13494705	Polichalur	Polichalur	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.9891	80.1418	21906
1259440	Pollachi	पोल्लाची	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.6583	77.0085	90180
1259434	Polur	Polur	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.5122	79.1240	28123
11655584	Ponmana	Ponmana	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3552	77.3283	15554
1259413	Ponnamaravati	Ponnamaravati	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	10.2803	78.5360	12676
11659962	Ponnampatti	Ponnampatti	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.3668	78.3955	12167
1259409	Ponneri	Ponneri	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.3387	80.1949	31025
1259400	Poonamalle	Poonamalle	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.0489	80.1149	60607
1465622	Porur	Porur	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.0357	80.1582	46690
11556532	Pottaneri Nallakavundanpatti	Pottaneri Nallakavundanpatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.8039	77.8567	25133
1259361	Pottanur	Pottanur	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.1098	77.9888	18455
11655856	Puderiyur	Puderiyur	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2152	77.4336	5576
1259297	Pudukkottai	Pudukkottai	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	10.3813	78.8214	117630
11664510	Pudukkottai	Pudukkottai	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9373	78.0533	15769
13494675	Pudupalayam	Pudupalayam	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.3620	78.8776	11382
10766938	Pudupattanam	Pudupattanam	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.5085	80.1498	21151
1259294	Puduppatti	Puduppatti	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.1522	78.2121	7570
11654667	Puduppatti	Puduppatti	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.6171	77.6375	8316
11680349	Puduppatti	Puduppatti	Theni	Theni	Tamil Nadu	Tamil Nadu	9.7658	77.3065	11511
11684164	Puduppatti	Puduppatti	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.4965	78.2706	7478
1259292	Pudur	Pudur	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9980	79.1435	11432
1259293	Pudur	Pudur	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	9.2917	78.1385	8891
11522093	Pudur	Pudur	Erode	Erode	Tamil Nadu	Tamil Nadu	11.4360	77.6760	17240
11657000	Pudur	Pudur	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.8692	77.9938	8012
11680322	Pudur	Pudur	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	9.0001	77.2076	12457
11682097	Pudur	Pudur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6327	78.1051	11173
1259290	Puduvayal	Puduvayal	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.3301	80.1458	9742
8442575	Puduvayal	पुदुवयल	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	10.1034	78.8462	11284
1259286	Pugalur	Pugalur	Karur	Karur	Tamil Nadu	Tamil Nadu	11.0740	78.0209	23408
11683523	Pugalur Agraharam	Pugalur Agraharam	Karur	Karur	Tamil Nadu	Tamil Nadu	11.0883	78.0065	5556
11712127	Pulambadi	Pulambadi	Perambalur	Perambalur	Tamil Nadu	Tamil Nadu	11.4124	78.7141	10737
11532639	Pulampatti	Pulampatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6573	77.7658	9477
11662149	Pulangudi	Pulangudi	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.7266	78.8073	13469
11441185	Puliyankannu	Puliyankannu	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.9392	79.3079	20171
1259263	Puliyankudi	Puliyankudi	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	9.1749	77.3980	66034
13494635	Puliyoorsalai	Puliyoorsalai	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.4197	77.1972	6361
1259261	Puliyur	Puliyur	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	10.6337	78.8414	11174
8442535	Puliyur	Puliyur	Karur	Karur	Tamil Nadu	Tamil Nadu	10.9499	78.1453	12720
1259259	Pullambadi	Pullambadi	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.9411	78.9104	10288
11500448	Puluvappatti	Puluvappatti	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9630	76.8158	12853
1259222	Punjai Puliyampatti	Punjai Puliyampatti	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3516	77.1667	18967
13494670	Puthukkadai	Puthukkadai	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2759	77.1793	9909
11655921	Puttalam	Puttalam	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.0981	77.4640	13073
11655810	Puttantura	Puttantura	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1027	77.4188	5386
11663316	Puvalur	Puvalur	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.8986	78.8303	7905
13494717	Puzhal	Puzhal	Chennai	Chennai	Tamil Nadu	Tamil Nadu	13.1647	80.2039	31665
1465867	Rajakilpakkam	Rajakilpakkam	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.9194	80.1697	37906
1258916	Rajapalayam	Rajapalayam	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.4530	77.5533	130442
1258900	Rajasingamangalam	Rajasingamangalam	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.6357	78.8461	14565
11461746	Rakkiyapalaiyam	Rakkiyapalaiyam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.1061	76.9425	18749
11500549	Ramachettipalaiyam	Ramachettipalaiyam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9582	76.9201	17809
1258740	Ramanathapuram	रामनाथपुरम	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.3716	78.8308	65314""",
        """13494722	Ramapuram	Ramapuram	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.0318	80.1824	52295
1258698	Rameswaram	रामेश्वरम	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.2885	79.3127	44856
11422054	Rangapuram	Rangapuram	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.1448	79.3977	5044
1258451	Ranipet	Ranipet	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.9247	79.3333	264330
1258386	Rasipuram	Rasipuram	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.4601	78.1864	50244
11680655	Rayagiri	Rayagiri	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	9.3037	77.4475	11223
1466025	Reddipalaiyam	Reddipalaiyam	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.1078	80.1206	29511
13494704	Reethapuram	Reethapuram	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1843	77.2481	21177
11572154	Rudravati	Rudravati	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	10.8743	77.4103	6807
1257749	Saint Thomas Mount	Saint Thomas Mount	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	13.0033	80.1961	43795
11664575	Sakkimangalam	Sakkimangalam	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.8812	78.1924	10854
11678557	Salamedu	Salamedu	Villupuram	Villupuram	Tamil Nadu	Tamil Nadu	11.9088	79.4919	20854
11522157	Salangaippalaiyam	Salangaippalaiyam	Erode	Erode	Tamil Nadu	Tamil Nadu	11.4260	77.5707	15609
1257629	Salem	सेलम	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6538	78.1554	917414
11488277	Samalapuram	Samalapuram	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0724	77.1980	20691
1257549	Samattur	Samattur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.6027	77.0141	5762
1257547	Samayanallur	Samayanallur	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9792	78.0359	9227
1257546	Samayapuram	Samayapuram	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.9239	78.7435	5502
1257530	Samburvadakara	Samburvadakara	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	8.9986	77.3876	16709
11654845	Samsikapuram	Samsikapuram	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.4156	77.5917	14601
8224728	Sankagiri	Sankagiri	Salem	Salem	Tamil Nadu	Tamil Nadu	11.4760	77.8664	29467
13494673	Sankaramanallur	Sankaramanallur	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	10.4811	77.3621	10283
1257379	Sankarankovil	Sankarankovil	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	9.1705	77.5411	57277
11663179	Sankarapatti	Sankarapatti	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	10.0477	78.7472	26536
13494703	Sankaraperi	Sankaraperi	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.8387	78.1051	19844
13494640	Sankarnagar	Sankarnagar	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.7969	77.7340	7095
11520218	Sarkar Periyapalaiyam	Sarkar Periyapalaiyam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1315	77.4045	5986
1257004	Sathankulam	Sathankulam	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.4416	77.9135	14193
1256989	Sathyamangalam	सत्यमंगलम	Erode	Erode	Tamil Nadu	Tamil Nadu	11.5053	77.2383	37816
11441897	Sattiyavijayanagaram	Sattiyavijayanagaram	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.6759	79.3181	5894
1256995	Sattur	Sattur	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.3559	77.9246	31856
1256931	Sawyerpuram	सायरपुरम	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.6822	78.0265	12792
1256934	Sayalgudi	सायलगुड़ी	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.1692	78.4470	14801
11682147	Sedaikavundanur	Sedaikavundanur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6403	78.1806	7823
11682115	Selattanpatti	Selattanpatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6628	78.0946	6659
11423412	Sembedu	Sembedu	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	13.1298	79.5634	12548
13494643	Sembianallur	Sembianallur	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1773	77.2413	7586
11488357	Semmipalaiyam	Semmipalaiyam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.0093	77.2357	8429
11657535	Senapparetti	Senapparetti	Karur	Karur	Tamil Nadu	Tamil Nadu	10.9625	78.1132	22447
1256857	Sendamangalam	Sendamangalam	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.2811	78.2342	19750
11711973	Sendarappatti	Sendarappatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.4373	78.5215	14308
13494662	Senur	Senur	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9470	79.1071	9078
9884965	Sethiyathope	Sethiyathope	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.4369	79.5425	8824
11441187	Settithangal	Settithangal	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.9565	79.3371	7780
11680678	Settiyarpatti	Settiyarpatti	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.3935	77.4935	17520
1256783	Settur	Settur	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.4056	77.4784	20228
11442958	Sevilimedu	Sevilimedu	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.8083	79.6864	23454
13494678	Sevugampatti	Sevugampatti	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.1988	77.8046	11730
11348609	Sevur	Sevur	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9555	78.8531	11356
1256608	Shenkottai	Shenkottai	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	8.9774	77.2463	26823
1274005	Sholavandan	Sholavandan	Madurai	Madurai	Tamil Nadu	Tamil Nadu	10.0216	77.9609	22578
6693809	Sholinganallur	Sholinganallur	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.8900	80.2313	35602
1256435	Sholinghur	Sholinghur	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	13.1181	79.4202	30856
11460468	Sholur	Sholur	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.4852	76.6556	9745
13494671	Sikkarayapuram	Sikkarayapuram	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	13.0177	80.1027	10187
11664576	Silaiman	Silaiman	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.8731	78.1906	6436
11658143	Silappadi	Silappadi	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.3940	78.0078	17824
8199699	Singampunari	सिंगमपुनरी	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	10.1862	78.4150	18143
1256184	Singanallur	Singanallur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9990	77.0324	31239
1256181	Singapperumalkovil	Singapperumalkovil	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.7595	80.0075	13566
11682491	Sirappalli	Sirappalli	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.4544	78.2453	12403
1256075	Sirkazhi	Sirkazhi	Mayiladuthurai district	Mayiladuthurai district	Tamil Nadu	Tamil Nadu	11.2372	79.7358	34927
11662067	Sirugamani	Sirugamani	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.8950	78.5301	10743
13494632	Sirukalathur	Sirukalathur	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.9823	80.0549	6117
11442889	Sirukkaveripakkam	Sirukkaveripakkam	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.8530	79.6772	8032
1256027	Sirumugai	Sirumugai	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.3214	77.0052	20066
11184427	Sithurajapuram	Sithurajapuram	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.4214	77.7873	16860
1255953	Sivaganga	शिवगङ्गा	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	9.8470	78.4836	42785
1255950	Sivagiri	Sivagiri	Erode	Erode	Tamil Nadu	Tamil Nadu	11.1203	77.7881	16779
1255951	Sivagiri	Sivagiri	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	9.3446	77.4291	23040
11661417	Sivagirippatti	Sivagirippatti	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.4502	77.5303	17306
1255947	Sivakasi	चिवकाचि	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.4500	77.7980	234704
11655374	Sivandipuram	Sivandipuram	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.7067	77.4000	14281
11461651	Somampalaiyam	Somampalaiyam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0484	76.8973	14787
13494682	South Kannanur	South Kannanur	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.9194	78.7401	13073
1255640	Srimushnam	Srimushnam	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.4012	79.4038	13971
1255630	Sriperumbudur	Sriperumbudur	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.9676	79.9420	24864
11677612	Srirampuram	Srirampuram	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.4346	77.8075	10653
1255620	Srivaikuntam	Srivaikuntam	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.6293	77.9128	15847
1255616	Srivilliputhur	श्रीविल्लीपुतूर	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.5127	77.6337	75396
11488243	Srvanampatti	Srvanampatti	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0764	77.0045	32920
1255584	Suchindram	Suchindram	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1544	77.4670	13193
11563145	Suleswaranpatti	Suleswaranpatti	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.6388	77.0084	20104
1255484	Sulur	सुलूर	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0243	77.1256	27909
11563175	Sundakkampalaiyam	Sundakkampalaiyam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	10.5666	77.2135	16459
11654695	Sundarapandiyam	Sundarapandiyam	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.6127	77.6738	8513
11522317	Surampatti	Surampatti	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3273	77.7112	41782
1255372	Surandai	Surandai	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	8.9757	77.4192	35272
1466005	Surappattu	Surappattu	Chennai	Chennai	Tamil Nadu	Tamil Nadu	13.1429	80.1917	10444
11522212	Suryampalaiyam	Suryampalaiyam	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.4045	77.7123	28585
1255283	Swamimalai	Swamimalai	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.9575	79.3293	7289
11655648	Tadikarakonam	Tadikarakonam	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3302	77.4149	6241
8442529	Tadikombu	Tadikombu	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.4390	77.9546	18838
13494652	Tajpura	Tajpura	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.8933	79.3192	8075
1255207	Takkolam	Takkolam	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	13.0164	79.7325	13983
1255179	Talainayar Agraharam	Talainayar Agraharam	Nagapattinam	Nagapattinam	Tamil Nadu	Tamil Nadu	10.5614	79.7723	12798
11461621	Talaiyur	Talaiyur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0102	76.8490	11500
11662078	Talakkudi	Talakkudi	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.8737	78.7181	5740
11661675	Tamaraikkulam	Tamaraikkulam	Theni	Theni	Tamil Nadu	Tamil Nadu	10.1085	77.5553	12372
11655925	Tamarakutamkudiyiruppu	Tamarakutamkudiyiruppu	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1014	77.4937	11872
1255062	Tambaram	तांबरम	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.9246	80.1271	174787
1255044	Tammampatti	Tammampatti	Salem	Salem	Tamil Nadu	Tamil Nadu	11.4413	78.4887	21503
11664560	Tanakkangulam	Tanakkangulam	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.8877	78.0397	14328
11657313	Tandoni	Tandoni	Karur	Karur	Tamil Nadu	Tamil Nadu	10.9261	78.0941	53854
1254910	Taramangalam	Taramangalam	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6940	77.9703	30222
11522111	Tattankuttai	Tattankuttai	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.4352	77.7237	24708
1254842	Tattayyangarpettai	Tattayyangarpettai	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	11.1242	78.4492	12980
11655872	Tazhakudi	Tazhakudi	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2348	77.4533	8992
11655514	Temanur	Temanur	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3326	77.2524	12715
11442981	Tenambakkam	Tenambakkam	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.8102	79.7341	13994
11655918	Tengampudur	Tengampudur	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1158	77.4579	14538
11656625	Terku Kallikulam	Terku Kallikulam	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.3528	77.6637	5980
11655976	Terur	Terur	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1733	77.4651	7615
1254712	Tevaram	Tevaram	Theni	Theni	Tamil Nadu	Tamil Nadu	9.8967	77.2809	16079
1254649	Thanjavur	तंजावुर	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.7852	79.1391	291067
1254904	Tharangambadi	Tharangambadi	Mayiladuthurai district	Mayiladuthurai district	Tamil Nadu	Tamil Nadu	11.0276	79.8542	23191
1254744	Thenkasi	Thenkasi	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	8.9600	77.3153	70545
11532835	Thevur	Thevur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5240	77.7539	8548
8442323	Thimiri	Thimiri	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.8283	79.3079	16246
1254378	Thirukattupalli	Thirukattupalli	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.8443	78.9565	12972
1254342	Thiruthani	Thiruthani	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.1759	79.6164	44781
1254341	Thiruthuraipoondi	Thiruthuraipoondi	Thiruvarur	Thiruvarur	Tamil Nadu	Tamil Nadu	10.5282	79.6327	24404
1254590	Thiruvaiyaru	Thiruvaiyaru	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.8841	79.1036	16164
1254589	Thiruvarur	तिरुवरुर	Thiruvarur	Thiruvarur	Tamil Nadu	Tamil Nadu	10.7727	79.6368	58777
1254321	Thiruvidaimaruthur	Thiruvidaimaruthur	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.9986	79.4523	14786
8199724	Thondamuthur	Thondamuthur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9908	76.8418	11492
8629640	Thoothukudi	तूतुकुडि	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.7674	78.1342	410760
13494645	Thorapadi	Thorapadi	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.8915	79.1238	16700
8223937	Thottiyam	तोट्टियम	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.9900	78.3341	14909
8223939	Thuraiyur	Thuraiyur	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	11.1480	78.5991	32439
11712136	Tidavur	Tidavur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.4940	78.6975	8230
8442002	Tikkanbankad	Tikkanbankad	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2216	77.2733	14086
11522441	Tindal	Tindal	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3169	77.6742	15440
1254444	Tindivanam	Tindivanam	Villupuram	Villupuram	Tamil Nadu	Tamil Nadu	12.2340	79.6555	72796
11655735	Tingalachi	Tingalachi	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2010	77.3036	13567
1254436	Tinnanur	Tinnanur	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.1145	80.0271	37095
1254390	Tiruchchendur	Tiruchchendur	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.4972	78.1191	32171
1254385	Tiruchengode	तिरुचेंगोड	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.3802	77.8944	95335
1254388	Tiruchirappalli	ट्रिचिमलैदुर्गम्	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.8155	78.6965	1022518
1254380	Tirukkalikkunram	Tirukkalikkunram	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.6080	80.0555	29391
1254377	Tirukkoyilur	Tirukkoyilur	Kallakurichi district	Kallakurichi district	Tamil Nadu	Tamil Nadu	11.9662	79.2026	30212
1254376	Tirukurangudi	Tirukurangudi	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.4365	77.5657	9342
11500564	Tirumalaiyampalaiyam	Tirumalaiyampalaiyam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.8790	76.9295	12164
1254372	Tirumangalam	Tirumangalam	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.8231	77.9838	51194
1466093	Tirumeshi	Tirumeshi	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.0534	80.0600	19733
1254367	Tirumullaivasal	Tirumullaivasal	Mayiladuthurai district	Mayiladuthurai district	Tamil Nadu	Tamil Nadu	11.2400	79.8371	13234
11520175	Tirumuruganpundi	Tirumuruganpundi	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1649	77.3084	31528
11604632	Tirunageswaram	Tirunageswaram	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.9646	79.4293	15082
1254361	Tirunelveli	तिरुनलवेली	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.7274	77.6838	1435844
1254358	Tirupananthal	Tirupananthal	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	11.0923	79.4525	11169""",
        """1254354	Tirupattur	Tirupattur	Tirupattur district	Tirupattur district	Tamil Nadu	Tamil Nadu	12.4924	78.5680	64125
11664417	Tiruppalai	Tiruppalai	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9779	78.1329	19305
1254359	Tiruppalaikudi	Tiruppalaikudi	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.5461	78.9172	8824
1254356	Tirupparangunram	Tirupparangunram	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.8815	78.0731	50004
1254351	Tirupporur	Tirupporur	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.7259	80.1895	13666
11607142	Tiruppundurutti	Tiruppundurutti	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.8621	79.0815	9074
1254348	Tiruppur	तिरुपुर	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1154	77.3546	963173
1254347	Tiruppuvanam	Tiruppuvanam	Sivaganga	Sivaganga	Tamil Nadu	Tamil Nadu	9.8256	78.2579	24554
1466017	Tirurageswaram	Tirurageswaram	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	13.0092	80.1475	11551
1254343	Tiruttangal	Tiruttangal	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.4833	77.8333	55362
1254333	Tiruvalam	Tiruvalam	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9825	79.2661	9153
1254331	Tiruvallur	तिरुवल्लुर	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.1438	79.9089	56074
1254329	Tiruvankod	Tiruvankod	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2452	77.3010	18723
1254327	Tiruvannamalai	Tiruvannamalai	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.2266	79.0746	145278
11655515	Tiruvattar	Tiruvattar	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3307	77.2673	18985
1254325	Tiruvengadam	Tiruvengadam	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	9.2586	77.6748	8337
1254323	Tiruvennanallur	Tiruvennanallur	Villupuram	Villupuram	Tamil Nadu	Tamil Nadu	11.8589	79.3665	9623
11663359	Tiruverumbur	Tiruverumbur	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.7937	78.7690	23156
1254320	Tiruvottiyur	Tiruvottiyur	Chennai	Chennai	Tamil Nadu	Tamil Nadu	13.1582	80.3018	249446
1254317	Tisaiyanvilai	Tisaiyanvilai	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.3370	77.8678	23702
1254301	Tittachcheri	Tittachcheri	Nagapattinam	Nagapattinam	Tamil Nadu	Tamil Nadu	10.8674	79.7893	9245
1254300	Tittagudi	Tittagudi	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.4072	79.1222	22894
13494664	Tittangulam	Tittangulam	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	9.1706	77.8983	9115
1466057	Tolur	Tolur	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.1308	79.9580	5698
11453263	Tondalam	Tondalam	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.5014	76.3498	44590
1254249	Tondi	Tondi	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.7417	79.0177	18465
11532610	Toramangalam	Toramangalam	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6930	77.9031	5322
11683541	Tottakkurichchi	Tottakkurichchi	Karur	Karur	Tamil Nadu	Tamil Nadu	11.0713	78.0315	10969
11655503	Triparappu	Triparappu	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3948	77.2659	22401
1254136	Tudiyalur	Tudiyalur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0816	76.9446	33924
1254043	Turaiyur	Turaiyur	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	11.1497	78.5987	32134
11662151	Tuvagudi	Tuvagudi	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.7472	78.8213	38887
1254012	Tyagadurgam	Tyagadurgam	Kallakurichi district	Kallakurichi district	Tamil Nadu	Tamil Nadu	11.7411	79.0770	18605
1253981	Udaiyarpalaiyam	Udaiyarpalaiyam	Ariyalur	Ariyalur	Tamil Nadu	Tamil Nadu	11.1873	79.2933	12688
1253972	Udangudi	Udangudi	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.4292	78.0297	19738
11345839	Udayendram	Udayendram	Tirupattur district	Tirupattur district	Tamil Nadu	Tamil Nadu	12.6962	78.6227	13837
1253944	Udumalaippettai	Udumalaippettai	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	10.5881	77.2478	61133
11604588	Ullur	Ullur	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.9706	79.4063	11673
1266511	Ulundurpet	Ulundurpet	Kallakurichi district	Kallakurichi district	Tamil Nadu	Tamil Nadu	11.6910	79.2873	23734
1465888	Unamaucheri	Unamaucheri	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.8608	80.1066	29122
13494709	Unnamalaikadai	Unnamalaikadai	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2996	77.2406	23656
11679792	Uppalavadi	Uppalavadi	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.7652	79.7764	7281
11657498	Uppidamangalam	Uppidamangalam	Karur	Karur	Tamil Nadu	Tamil Nadu	10.9034	78.1575	11292
1253719	Uppiliyapuram	Uppiliyapuram	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	11.2636	78.5139	7705
1253671	Usilampatti	Usilampatti	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9694	77.7862	35219
11679310	Usuppur	Usuppur	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.3816	79.6970	8221
1253622	Uthukkottai	Uthukkottai	Tamil Nadu	Tamil Nadu	Tamil Nadu	Tamil Nadu	13.3355	79.8900	12740
1253635	Uttamapalaiyam	Uttamapalaiyam	Theni	Theni	Tamil Nadu	Tamil Nadu	9.8070	77.3272	29050
1253634	Uttangarai	Uttangarai	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.2671	78.5378	18470
1253623	Uttiramerur	Uttiramerur	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.6143	79.7575	25194
1253621	Uttukkuli	Uttukkuli	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1689	77.4543	10130
11484545	Uttukuli	Uttukuli	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.6519	76.9778	16354
8948694	V.S.K.Valasai (Dindigul-Dist.)	V.S.K.Valasai (Dindigul-Dist.)	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.3155	78.1514	17865
11680724	Vadakarai Kil Pidagai	Vadakarai Kil Pidagai	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	9.0401	77.2741	20821
11184312	Vadakkanandal	Vadakkanandal	Kallakurichi district	Kallakurichi district	Tamil Nadu	Tamil Nadu	11.7817	78.8354	23034
11656548	Vadakkankulam	Vadakkankulam	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.2588	77.6084	9220
1253605	Vadakku Valliyur	Vadakku Valliyur	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.3829	77.6122	29417
1253127	Vadakku Viravanallur	Vadakku Viravanallur	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.6979	77.5192	19689
1253595	Vadamadurai	वडमदुरा	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.4408	78.0978	18015
11185892	Vadavalli	Vadavalli	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0247	76.8973	39873
1253579	Vadipatti	वाडिपट्टी	Madurai	Madurai	Tamil Nadu	Tamil Nadu	10.0848	77.9611	26830
11661673	Vadugappatti	Vadugappatti	Theni	Theni	Tamil Nadu	Tamil Nadu	10.1036	77.5731	13204
1253530	Vaithisvarankoil	Vaithisvarankoil	Mayiladuthurai district	Mayiladuthurai district	Tamil Nadu	Tamil Nadu	11.1958	79.7074	7676
11654915	Vaittilingapuram	Vaittilingapuram	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.4751	77.6098	9538
11345838	Valaiyampattu	Valaiyampattu	Tirupattur district	Tirupattur district	Tamil Nadu	Tamil Nadu	12.6927	78.6347	10076
1253504	Valangaiman	Valangaiman	Thiruvarur	Thiruvarur	Tamil Nadu	Tamil Nadu	10.8901	79.3932	11754
1253503	Valantaravai	Valantaravai	Ramanathapuram	Ramanathapuram	Tamil Nadu	Tamil Nadu	9.3391	78.8871	7498
11205158	Valathoor	Valathoor	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.8867	78.8465	5529
11663474	Valavandankottai	Valavandankottai	Tiruchirappalli	Tiruchirappalli	Tamil Nadu	Tamil Nadu	10.7607	78.8371	9202
1253490	Valavanur	वलवनूर	Villupuram	Villupuram	Tamil Nadu	Tamil Nadu	11.9209	79.5824	16745
11661110	Vallalappatti	Vallalappatti	Madurai	Madurai	Tamil Nadu	Tamil Nadu	10.0584	78.2873	8325
1253481	Vallam	Vallam	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.7199	79.0598	16758
1253472	Valparai	Valparai	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.3269	76.9512	90353
11655531	Valvachatottam	Valvachatottam	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2803	77.2561	16965
11441188	Vanapadi	Vanapadi	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.9622	79.3284	5334
11186262	Vanavasi	Vanavasi	Salem	Salem	Tamil Nadu	Tamil Nadu	11.7500	77.8801	7130
1253454	Vandalur	Vandalur	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.8924	80.0808	16852
1253452	Vandavasi	Vandavasi	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.5043	79.6056	31530
11664494	Vandiyur	Vandiyur	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9092	78.1609	28646
11422157	Vanganur	Vanganur	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.1829	79.4553	6584
1253437	Vaniyambadi	वनियामबादी	Tirupattur district	Tirupattur district	Tamil Nadu	Tamil Nadu	12.6816	78.6201	95061
11602339	Varadarajampettai	Varadarajampettai	Ariyalur	Ariyalur	Tamil Nadu	Tamil Nadu	11.3553	79.4186	8259
1253357	Vasudevanallur	Vasudevanallur	Tenkasi district	Tenkasi district	Tamil Nadu	Tamil Nadu	9.2417	77.4118	21361
13494689	Vathirairuppu	Vathirairuppu	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.6353	77.6389	16784
1253352	Vattalkundu	Vattalkundu	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.1607	77.7588	22928
13494656	Vavarai	Vavarai	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2921	77.1617	8362
12519184	Vazhapadi	Vazhapadi	Salem	Salem	Tamil Nadu	Tamil Nadu	11.6554	78.4012	17559
11500541	Vedappatti	Vedappatti	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9988	76.8960	11658
1253330	Vedaraniyam	Vedaraniyam	Nagapattinam	Nagapattinam	Tamil Nadu	Tamil Nadu	10.3721	79.8509	34266
1253328	Vedasandur	Vedasandur	Dindigul	Dindigul	Tamil Nadu	Tamil Nadu	10.5310	77.9502	12493
8347660	Veeraganur	वीरागनुर	Salem	Salem	Tamil Nadu	Tamil Nadu	11.4769	78.7352	11624
11557711	Vegarai	Vegarai	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.0902	77.9679	9330
11655751	Veillyachi	Veillyachi	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.1517	77.3366	13182
11520178	Velampalaiyam	Velampalaiyam	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.1376	77.3106	87427
1253308	Velankanni	Velankanni	Nagapattinam	Nagapattinam	Tamil Nadu	Tamil Nadu	10.6833	79.8333	11108
11441117	Velappakkam	Velappakkam	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.8525	79.2958	8174
13494629	Vellakkalpatty	Vellakkalpatty	Salem	Salem	Tamil Nadu	Tamil Nadu	11.7032	78.1034	5475
11461741	Vellakkinar	Vellakkinar	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0736	76.9566	15998
1253296	Vellakkovil	Vellakkovil	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	10.9463	77.7124	40359
8441952	Vellalur	Vellalur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.9775	77.0260	24872
1466027	Vellanur	Vellanur	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.1580	80.1063	6078
11519979	Vellarivalli	Vellarivalli	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.2672	77.4553	5070
11557462	Vellavadanparappu	Vellavadanparappu	Erode	Erode	Tamil Nadu	Tamil Nadu	11.1854	77.8424	7621
1253286	Vellore	भेल्लोर	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9184	79.1325	484690
1253278	Velur	Velur	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.1082	78.0011	25012
8223965	Vembadithalam	Vembadithalam	Salem	Salem	Tamil Nadu	Tamil Nadu	11.5674	78.0109	7331
11557605	Vengambur	Vengambur	Erode	Erode	Tamil Nadu	Tamil Nadu	11.1053	77.8783	7443
1466089	Vengattur	Vengattur	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.0999	79.9321	23292
1465868	Vengavasal	Vengavasal	Chengalpattu district	Chengalpattu district	Tamil Nadu	Tamil Nadu	12.8991	80.1690	13671
11439700	Vengikkal	Vengikkal	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.2642	79.0674	18244
13494668	Venkatachalapuram	Venkatachalapuram	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.3747	77.9101	9540
11341315	Venkatapuram	Venkatapuram	Krishnagiri	Krishnagiri	Tamil Nadu	Tamil Nadu	12.5344	78.2020	7430
8223944	Vennandur	Vennandur	Namakkal	Namakkal	Tamil Nadu	Tamil Nadu	11.5152	78.0907	14568
11186058	Veppathur	Veppathur	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	11.0161	79.4418	7949
11655546	Verukulambu	Verukulambu	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2953	77.2939	19730
1253219	Vettaikkaranpudur	Vettaikkaranpudur	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	10.5621	76.9130	18128
1253217	Vettavalam	Vettavalam	Tiruvannamalai	Tiruvannamalai	Tamil Nadu	Tamil Nadu	12.1077	79.2452	15506
1253186	Vijayapuri	Vijayapuri	Erode	Erode	Tamil Nadu	Tamil Nadu	11.2453	77.5007	7222
1253180	Vikramasingapuram	Vikramasingapuram	Tirunelveli Kattabo	Tirunelveli Kattabo	Tamil Nadu	Tamil Nadu	8.7148	77.3903	47241
1253177	Vikravandi	Vikravandi	Villupuram	Villupuram	Tamil Nadu	Tamil Nadu	12.0369	79.5460	12022
11664562	Vilachcheri	Vilachcheri	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.8937	78.0603	7787
11664517	Vilangudi	Vilangudi	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9458	78.0935	30884
11186050	Vilankurichi	Vilankurichi	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0715	77.0173	24235
11607797	Vilar	Vilar	Thanjavur	Thanjavur	Tamil Nadu	Tamil Nadu	10.7313	79.1554	9028
1253175	Vilattikulam	Vilattikulam	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	9.1323	78.1663	15277
12501140	Vilavancode	Vilavancode	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.3129	77.2048	8277
11655538	Vilavur	Vilavur	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2669	77.3052	14320
11186049	Villukuri	Villukuri	Kanniyakumari	Kanniyakumari	Tamil Nadu	Tamil Nadu	8.2226	77.3732	15304
1253166	Villupuram	Villupuram	Villupuram	Villupuram	Tamil Nadu	Tamil Nadu	11.9398	79.4924	97380
1253147	Viraganur	Viraganur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.4761	78.7355	10854
11664492	Viraganur	Viraganur	Madurai	Madurai	Tamil Nadu	Tamil Nadu	9.9036	78.1552	7121
11461632	Virakeralam	Virakeralam	Coimbatore	Coimbatore	Tamil Nadu	Tamil Nadu	11.0077	76.9126	23841
1253145	Viralimalai	Viralimalai	Pudukkottai	Pudukkottai	Tamil Nadu	Tamil Nadu	10.6023	78.5471	10883
11520375	Virapandi	Virapandi	Tiruppur	Tiruppur	Tamil Nadu	Tamil Nadu	11.0625	77.3508	50301
11676053	Virapandiyanpattanam	Virapandiyanpattanam	Thoothukkudi	Thoothukkudi	Tamil Nadu	Tamil Nadu	8.5190	78.1183	6015
11522311	Virappanchathiram	Virappanchathiram	Erode	Erode	Tamil Nadu	Tamil Nadu	11.3531	77.7125	84453
1466021	Viraraghavapuram	Viraraghavapuram	Thiruvallur	Thiruvallur	Tamil Nadu	Tamil Nadu	13.0731	80.1078	64698
1253122	Virinchipuram	Virinchipuram	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9234	79.0219	7699
11556470	Virnur	Virnur	Salem	Salem	Tamil Nadu	Tamil Nadu	11.8443	77.8473	16665
8442172	Virudampattu	Virudampattu	Vellore	Vellore	Tamil Nadu	Tamil Nadu	12.9595	79.1444	7662
8223970	Virudhachalam	विरुद्धचलम्	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.5150	79.3282	73585
1253113	Virudunagar	Virudunagar	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.5851	77.9579	73273
1253098	Visharam	Visharam	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.9181	79.2776	44786
13494713	Viswanatham	Viswanatham	Virudhunagar	Virudhunagar	Tamil Nadu	Tamil Nadu	9.4295	77.8003	25555
1253080	Vriddhachalam	Vriddhachalam	Cuddalore	Cuddalore	Tamil Nadu	Tamil Nadu	11.5183	79.3241	61498
11461184	Vubatalai	Vubatalai	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.3597	76.7649	10852
1252998	Walajabad	Walajabad	Kancheepuram	Kancheepuram	Tamil Nadu	Tamil Nadu	12.7904	79.8236	14684
1252997	Walajapet	Walajapet	Ranipet district	Ranipet district	Tamil Nadu	Tamil Nadu	12.9251	79.3663	47498
1252887	Wellington	Wellington	Nilgiris	Nilgiris	Tamil Nadu	Tamil Nadu	11.3655	76.7844	20254
1252734	Yercaud	यरकौड	Salem	Salem	Tamil Nadu	Tamil Nadu	11.7760	78.2093	11582""",
        """10525684	Achampet	Achampet	Nagarkurnool	Nagarkurnool	Telangana	Telangana	16.3982	78.6376	20721
1279344	Adilabad	Adilabad	Adilabad	Adilabad	Telangana	Telangana	19.6720	78.5359	118526
1279074	Alampur	Alampur	Jogulamba Gadwal	Jogulamba Gadwal	Telangana	Telangana	15.8799	78.1335	14060
13494728	Allipur	Allipur	Sangareddy	Sangareddy	Telangana	Telangana	17.6763	77.6289	11276
10524013	Aminpur	Aminpur	Sangareddy	Sangareddy	Telangana	Telangana	17.5242	78.3227	36452
1278697	Amur	Amur	Nizamabad	Nizamabad	Telangana	Telangana	18.7928	78.2767	64023
1278621	Andol	Andol	Sangareddy	Sangareddy	Telangana	Telangana	17.8146	78.0771	24645
1445585	Anwaram	Anwaram	Sangareddy	Sangareddy	Telangana	Telangana	17.6330	78.3795	6840
1278282	Asifabad	Asifabad	Kumuram Bheem Asifabad	Kumuram Bheem Asifabad	Telangana	Telangana	19.3585	79.2841	23059
1278200	Atmakur	Atmakur	Wanaparthy	Wanaparthy	Telangana	Telangana	16.3380	77.8085	12297
10525092	Badepalli	Badepalli	Mahbubnagar	Mahbubnagar	Telangana	Telangana	16.7549	78.1443	32598
1445310	Balapur	Balapur	Rangareddi	Rangareddi	Telangana	Telangana	17.3102	78.4997	8280
1445309	Bandlaguda	Bandlaguda	Rangareddi	Rangareddi	Telangana	Telangana	17.3511	78.3912	12734
1277216	Banswada	Banswada	Kamareddy	Kamareddy	Telangana	Telangana	18.3773	77.8801	28384
10524017	Baspalli	Baspalli	Sangareddy	Sangareddy	Telangana	Telangana	17.5391	78.3636	27563
7302806	Bellampalli	Bellampalli	Mancherial	Mancherial	Telangana	Telangana	19.0558	79.4930	66660
1276328	Bhadrachalam	Bhadrachalam	Bhadradri Kothagudem	Bhadradri Kothagudem	Telangana	Telangana	17.6685	80.8889	50087
1276249	Bhaisa	Bhaisa	Nirmal	Nirmal	Telangana	Telangana	19.1129	77.9634	49764
1445132	Bhanur	Bhanur	Sangareddy	Sangareddy	Telangana	Telangana	17.4899	78.1774	9203
10973307	Bhimavaram	Bhimavaram	Hanamkonda	Hanamkonda	Telangana	Telangana	18.0299	79.5391	13841
1275848	Bhongir	Bhongir	Yadadri Bhuvanagiri	Yadadri Bhuvanagiri	Telangana	Telangana	17.5154	78.8856	53339
12522576	Bhupalpally	Bhupalpally	Jayashankar Bhupalapally	Jayashankar Bhupalapally	Telangana	Telangana	18.4287	79.8638	42387
1275759	Bibinagar	Bibinagar	Yadadri Bhuvanagiri	Yadadri Bhuvanagiri	Telangana	Telangana	17.4728	78.7960	8320
1275391	Bodhan	Bodhan	Nizamabad	Nizamabad	Telangana	Telangana	18.6621	77.8858	77573
11038551	Bodupal	Bodupal	Medchal Malkajgiri	Medchal Malkajgiri	Telangana	Telangana	17.4188	78.5843	43692
10524016	Bolarum	Bolarum	Sangareddy	Sangareddy	Telangana	Telangana	17.5561	78.3482	34667
1445616	Bontapalli	Bontapalli	Sangareddy	Sangareddy	Telangana	Telangana	17.6624	78.3640	6608
10466215	Boyapalli	Boyapalli	Mahbubnagar	Mahbubnagar	Telangana	Telangana	16.7808	77.9910	9247
1445624	Chandur	Chandur	Medak	Medak	Telangana	Telangana	17.8745	78.1002	11220
10485745	Chandur	Chandur	Nalgonda District	Nalgonda District	Telangana	Telangana	16.9809	79.0588	10880
11039180	Chautapal	Chautapal	Yadadri Bhuvanagiri	Yadadri Bhuvanagiri	Telangana	Telangana	17.2580	78.8978	19092
11184816	Chegunta	Chegunta	Medak	Medak	Telangana	Telangana	17.9713	78.4592	5747
12519268	Chinnachintakunta	Chinnachintakunta	Mahbubnagar	Mahbubnagar	Telangana	Telangana	16.4466	77.8063	5637
1274142	Chinnur	Chinnur	Mancherial	Mancherial	Telangana	Telangana	18.8578	79.7956	23579
1445648	Chitkul	Chitkul	Sangareddy	Sangareddy	Telangana	Telangana	17.5587	78.2226	5596
1274029	Chityal	Chityal	Nalgonda District	Nalgonda District	Telangana	Telangana	17.2316	79.1281	13752
12519678	Chunchupally	Chunchupally	Bhadradri Kothagudem	Bhadradri Kothagudem	Telangana	Telangana	17.5233	80.6041	19944
7302812	Dasnapur	Dasnapur	Adilabad	Adilabad	Telangana	Telangana	19.6540	78.5121	22216
10875997	Devapur	Devapur	Mancherial	Mancherial	Telangana	Telangana	19.0443	79.3499	9683
1273109	Devarkonda	Devarkonda	Nalgonda District	Nalgonda District	Telangana	Telangana	16.6919	78.9207	29731
10972498	Dharmaram	Dharmaram	Karimnagar	Karimnagar	Telangana	Telangana	18.3038	79.4892	11537
1272367	Dornakal	Dornakal	Mahabubabad	Mahabubabad	Telangana	Telangana	17.4447	80.1491	15350
1272680	Dundigal	Dundigal	Medchal Malkajgiri	Medchal Malkajgiri	Telangana	Telangana	17.6080	78.4146	13465
1271940	Farrukhnagar	Farrukhnagar	Rangareddi	Rangareddi	Telangana	Telangana	17.0779	78.2034	45675
7302810	Gaddi Annaram	Gaddi Annaram	Rangareddi	Rangareddi	Telangana	Telangana	17.3669	78.5242	53622
1271819	Gadwal	Gadwal	Jogulamba Gadwal	Jogulamba Gadwal	Telangana	Telangana	16.2350	77.7956	63177
1271777	Gajwel	Gajwel	Siddipet	Siddipet	Telangana	Telangana	17.8482	78.6829	24961
13494724	Garimellapadu	Garimellapadu	Bhadradri Kothagudem	Bhadradri Kothagudem	Telangana	Telangana	17.5389	80.6225	6296
1271380	Ghanpur	Ghanpur	Jangoan	Jangoan	Telangana	Telangana	17.8500	79.3667	12721
1445378	Ghatkesar	Ghatkesar	Medchal Malkajgiri	Medchal Malkajgiri	Telangana	Telangana	17.4508	78.6837	19763
10483781	Gorrakunta	Gorrakunta	Warangal Rural	Warangal Rural	Telangana	Telangana	17.9762	79.6450	13159
1270789	Gudur	Gudur	Yadadri Bhuvanagiri	Yadadri Bhuvanagiri	Telangana	Telangana	17.4917	78.8230	5647
10585952	Gunpuram	Gunpuram	Nizamabad	Nizamabad	Telangana	Telangana	18.6109	78.1941	5182
10483793	Guntur	Guntur	Hanamkonda	Hanamkonda	Telangana	Telangana	17.9962	79.6445	13183
1269843	Hyderabad	हैदराबाद	Hyderabad	Hyderabad	Telangana	Telangana	17.3840	78.4564	6993262
1269839	Ibrahimpatan	Ibrahimpatan	Rangareddi	Rangareddi	Telangana	Telangana	17.1957	78.6510	12349
1269823	Ichora	Ichora	Adilabad	Adilabad	Telangana	Telangana	19.4297	78.4528	12358
10468914	Isnapuram	Isnapuram	Sangareddy	Sangareddy	Telangana	Telangana	17.5424	78.1995	8276
1269625	Jadcherla	Jadcherla	Mahbubnagar	Mahbubnagar	Telangana	Telangana	16.7738	78.1367	17958
1269562	Jagtial	Jagtial	Jagitial	Jagitial	Telangana	Telangana	18.7947	78.9166	103930
13494727	Jallaram	Jallaram	Peddapalli	Peddapalli	Telangana	Telangana	18.7241	79.5710	9329
1269366	Jam	Jam	Nirmal	Nirmal	Telangana	Telangana	19.1934	78.2795	6426
1269256	Jangaon	Jangaon	Jangoan	Jangoan	Telangana	Telangana	17.7260	79.1524	52394
13494730	Jawaharnagar	Jawaharnagar	Medchal Malkajgiri	Medchal Malkajgiri	Telangana	Telangana	17.5100	78.5656	44562
1445348	Jiladiguda	Jiladiguda	Rangareddi	Rangareddi	Telangana	Telangana	17.3320	78.5255	27461
1268846	Jogipet	जोगिपेट	Sangareddy	Sangareddy	Telangana	Telangana	17.8356	78.0681	18494
10482944	Kadipikonda	Kadipikonda	Hanamkonda	Hanamkonda	Telangana	Telangana	17.9637	79.5098	8685
8541672	Kagaznagar	Kagaznagar	Kumuram Bheem Asifabad	Kumuram Bheem Asifabad	Telangana	Telangana	19.3316	79.4660	57583
1268300	Kalwakurti	Kalwakurti	Nagarkurnool	Nagarkurnool	Telangana	Telangana	16.6640	78.4914	28060
10673523	Kamalapuram	Kamalapuram	Mulugu	Mulugu	Telangana	Telangana	18.2680	80.4890	11493
1268259	Kamareddi	Kamareddi	Kamareddy	Kamareddy	Telangana	Telangana	18.3200	78.3418	80315
1267755	Karimnagar	Karimnagar	Karimnagar	Karimnagar	Telangana	Telangana	18.4392	79.1286	289821
1267567	Kasipet	Kasipet	Mancherial	Mancherial	Telangana	Telangana	19.0270	79.4381	5133
1267076	Khammam	खम्मम	Khammam	Khammam	Telangana	Telangana	17.2477	80.1437	196283
13494731	Khanapuram Haveli	Khanapuram Haveli	Khammam	Khammam	Telangana	Telangana	17.2624	80.1681	53442
1266589	Kiadgira	Kiadgira	Vikarabad	Vikarabad	Telangana	Telangana	17.2525	77.4334	6711
10524202	Kismatpur	Kismatpur	Rangareddi	Rangareddi	Telangana	Telangana	17.3341	78.3925	7288
1266416	Kodar	Kodar	Suryapet	Suryapet	Telangana	Telangana	16.9985	79.9656	64234
1445797	Kompalli	Kompalli	Medchal Malkajgiri	Medchal Malkajgiri	Telangana	Telangana	17.5450	78.4884	15575
12519582	Kondamallapally	Kondamallapally	Nalgonda District	Nalgonda District	Telangana	Telangana	16.7178	79.0020	9683
1266167	Konta	कोंटा	Khammam	Khammam	Telangana	Telangana	17.8049	81.3867	7038
1266124	Koratla	Koratla	Jagitial	Jagitial	Telangana	Telangana	18.8215	78.7119	66504
1266000	Kothakota	Kothakota	Wanaparthy	Wanaparthy	Telangana	Telangana	16.3800	77.9400	19042
1265938	Kottagudem	Kottagudem	Bhadradri Kothagudem	Bhadradri Kothagudem	Telangana	Telangana	17.5511	80.6178	79819
1265923	Kottapalli	Kottapalli	Karimnagar	Karimnagar	Telangana	Telangana	18.4954	79.0943	9899
10524196	Kottapeta	Kottapeta	Rangareddi	Rangareddi	Telangana	Telangana	17.3059	78.4910	12740
1445236	Kotur	Kotur	Rangareddi	Rangareddi	Telangana	Telangana	17.1484	78.2873	10519
1265767	Kukatpally	कुकातपल्ले	Medchal Malkajgiri	Medchal Malkajgiri	Telangana	Telangana	17.4849	78.4138	341709
7302832	Kyathampalle	Kyathampalle	Adilabad	Adilabad	Telangana	Telangana	19.6678	78.5289	42275
1265205	Lakshettipet	Lakshettipet	Mancherial	Mancherial	Telangana	Telangana	18.8667	79.2167	11322
7302826	Lal Bahadur Nagar	Lal Bahadur Nagar	Rangareddi	Rangareddi	Telangana	Telangana	17.3477	78.5576	261987
12519679	Laxmidevipally	Laxmidevipally	Bhadradri Kothagudem	Bhadradri Kothagudem	Telangana	Telangana	17.5699	80.6223	13442
7302827	Madhira	Madhira	Khammam	Khammam	Telangana	Telangana	16.9233	80.3631	22716
1264409	Mahbubabad	Mahbubabad	Mahabubabad	Mahabubabad	Telangana	Telangana	17.5973	80.0021	42851
1264407	Mahbubnagar	Mahbubnagar	Mahbubnagar	Mahbubnagar	Telangana	Telangana	16.7438	77.9860	190400
1445131	Mailaram	Mailaram	Sangareddy	Sangareddy	Telangana	Telangana	17.5013	78.1239	11759
7302828	Malkajgiri	मलकाजगिरि	Medchal Malkajgiri	Medchal Malkajgiri	Telangana	Telangana	17.4478	78.5263	150000
10483704	Mamnur	Mamnur	Warangal Rural	Warangal Rural	Telangana	Telangana	17.9092	79.5926	6319
1263936	Mancherial	Mancherial	Mancherial	Mancherial	Telangana	Telangana	18.8707	79.4286	89935
7302829	Mandamarri	Mandamarri	Mancherial	Mancherial	Telangana	Telangana	18.9651	79.4748	66176
1263610	Manthani	Manthani	Peddapalli	Peddapalli	Telangana	Telangana	18.6509	79.6650	15661
7302836	Manuguru	Manuguru	Bhadradri Kothagudem	Bhadradri Kothagudem	Telangana	Telangana	17.9302	80.8267	32539
1263230	Medak	मेंडक	Medak	Medak	Telangana	Telangana	18.0453	78.2608	46880
1263226	Medchal	Medchal	Medchal Malkajgiri	Medchal Malkajgiri	Telangana	Telangana	17.6297	78.4814	35611
1445342	Medpalli	Medpalli	Medchal Malkajgiri	Medchal Malkajgiri	Telangana	Telangana	17.4061	78.6044	10787
7302835	Metpalle	Metpalle	Jagitial	Jagitial	Telangana	Telangana	18.8472	78.6256	50902
1263012	Miryalaguda	Miryalaguda	Nalgonda District	Nalgonda District	Telangana	Telangana	16.8722	79.5625	104918
12165955	Mulugu	Mulugu	Mulugu	Mulugu	Telangana	Telangana	18.1910	79.9430	297671
1445887	Muttargi	Muttargi	Sangareddy	Sangareddy	Telangana	Telangana	17.5410	78.2271	8777
1262230	Nagar Karnul	Nagar Karnul	Nagarkurnool	Nagarkurnool	Telangana	Telangana	16.4821	78.3247	29439
1445335	Nagavaram	Nagavaram	Medchal Malkajgiri	Medchal Malkajgiri	Telangana	Telangana	17.4886	78.6021	30502
1262093	Nakrekal	Nakrekal	Nalgonda District	Nalgonda District	Telangana	Telangana	17.1626	79.4275	29126
1262067	Nalgonda	नलगोंडा	Nalgonda District	Nalgonda District	Telangana	Telangana	17.0544	79.2671	154326
1261826	Narayankher	Narayankher	Sangareddy	Sangareddy	Telangana	Telangana	18.0341	77.7728	15610
1261823	Narayanpet	Narayanpet	Narayanpet	Narayanpet	Telangana	Telangana	16.7480	77.4954	41752
1261760	Narsampet	Narsampet	Warangal Rural	Warangal Rural	Telangana	Telangana	17.9279	79.8923	30963
10612618	Narsapuram	Narsapuram	Siddipet	Siddipet	Telangana	Telangana	18.1004	78.8802	6647
1261750	Narsingi	Narsingi	Medak	Medak	Telangana	Telangana	18.0447	78.4252	6445
10524136	Narsingi	Narsingi	Rangareddi	Rangareddi	Telangana	Telangana	17.3902	78.3569	9449
1261726	Naspur	Naspur	Mancherial	Mancherial	Telangana	Telangana	18.8458	79.4617	31244
1261288	Nirmal	निर्मल	Nirmal	Nirmal	Telangana	Telangana	19.0968	78.3441	88433
1261258	Nizamabad	Nizamabad	Nizamabad	Nizamabad	Telangana	Telangana	18.6715	78.0988	311152
13494725	Osmania University	Osmania University	Hyderabad	Hyderabad	Telangana	Telangana	17.4129	78.5263	6762
12522583	Palakurthy	Palakurthy	Peddapalli	Peddapalli	Telangana	Telangana	18.7165	79.3815	7380
1260667	Paloncha	Paloncha	Bhadradri Kothagudem	Bhadradri Kothagudem	Telangana	Telangana	17.6018	80.7051	75224
7302847	Palwancha	Palwancha	Bhadradri Kothagudem	Bhadradri Kothagudem	Telangana	Telangana	17.5815	80.6765	80199
1260168	Patancheru	Patancheru	Sangareddy	Sangareddy	Telangana	Telangana	17.5333	78.2645	46821
1259961	Peddapalli	Peddapalli	Peddapalli	Peddapalli	Telangana	Telangana	18.6136	79.3744	41171
11038553	Pirzadaguda	Pirzadaguda	Medchal Malkajgiri	Medchal Malkajgiri	Telangana	Telangana	17.3945	78.5905	32586
1445396	Pochampalli	Pochampalli	Yadadri Bhuvanagiri	Yadadri Bhuvanagiri	Telangana	Telangana	17.3492	78.8228	12972
10468899	Potreddipalli	Potreddipalli	Sangareddy	Sangareddy	Telangana	Telangana	17.5880	78.0798	11514
7302845	Quthbullapur	कुत्बुल्लापुर मण्डल	Medchal Malkajgiri	Medchal Malkajgiri	Telangana	Telangana	17.5011	78.4582	225816
10524011	Ramachandrapuran	Ramachandrapuran	Sangareddy	Sangareddy	Telangana	Telangana	17.5126	78.2885	15381
8347656	Ramagundam	रामगुंडं मण्डल	Peddapalli	Peddapalli	Telangana	Telangana	18.7550	79.4740	242979
1258742	Ramanapeta	Ramanapeta	Yadadri Bhuvanagiri	Yadadri Bhuvanagiri	Telangana	Telangana	17.2894	79.0942	10202
1258662	Ramgundam	Ramgundam	Peddapalli	Peddapalli	Telangana	Telangana	18.8008	79.4521	452261
10901477	Rekurti	Rekurti	Karimnagar	Karimnagar	Telangana	Telangana	18.4689	79.1119	7626
1257890	Sadasivpet	Sadasivpet	Sangareddy	Sangareddy	Telangana	Telangana	17.6193	77.9526	47920
10769741	Sadpalli	Sadpalli	Khammam	Khammam	Telangana	Telangana	17.2099	80.8364	31857
10916655	Saknepalli	Saknepalli	Mancherial	Mancherial	Telangana	Telangana	18.9286	79.4571	32385
1257431	Sangareddi	Sangareddi	Sangareddy	Sangareddy	Telangana	Telangana	17.6248	78.0867	72344
10769689	Sarapaka	Sarapaka	Bhadradri Kothagudem	Bhadradri Kothagudem	Telangana	Telangana	17.6913	80.8700	22149
7302851	Sathupalli	Sathupalli	Khammam	Khammam	Telangana	Telangana	17.2497	80.8690	40000
1256922	Secunderabad	सिकंदराबाद	Medchal Malkajgiri	Medchal Malkajgiri	Telangana	Telangana	17.5043	78.5426	204182
7302856	Serilingampalle	Serilingampalle	Sangareddy	Sangareddy	Telangana	Telangana	17.4931	78.3020	150525
7648816	Shamshabad	Shamshabad	Rangareddi	Rangareddi	Telangana	Telangana	17.2519	78.4184	32583
1256645	Shankrampet	Shankrampet	Medak	Medak	Telangana	Telangana	18.0493	77.9142	6227
1256377	Siddipet	Siddipet	Siddipet	Siddipet	Telangana	Telangana	18.1048	78.8486	66737
10337414	Singanuram	Singanuram	Mancherial	Mancherial	Telangana	Telangana	18.8222	79.5017	20061
1445156	Singapur	Singapur	Rangareddi	Rangareddi	Telangana	Telangana	17.4698	78.1257	24457""",
        """1256063	Sirpur	Sirpur	Kumuram Bheem Asifabad	Kumuram Bheem Asifabad	Telangana	Telangana	19.4795	79.5756	10116
1256039	Sirsilla	Sirsilla	Rajanna Sircilla	Rajanna Sircilla	Telangana	Telangana	18.3886	78.8105	83186
10481199	Sivunipalli	Sivunipalli	Jangoan	Jangoan	Telangana	Telangana	17.8441	79.3822	6242
1255909	Soanpeta	Soanpeta	Nizamabad	Nizamabad	Telangana	Telangana	18.9700	78.3563	6820
1255625	Sriramnagar	Sriramnagar	Rangareddi	Rangareddi	Telangana	Telangana	17.2665	78.2554	19550
1255344	Suriapet	Suriapet	Suryapet	Suryapet	Telangana	Telangana	17.1405	79.6205	111729
1255004	Tandur	Tandur	Vikarabad	Vikarabad	Telangana	Telangana	17.2485	77.5770	65115
13494726	Tangapur	Tangapur	Nagarkurnool	Nagarkurnool	Telangana	Telangana	16.3956	78.6266	7704
10916700	Tarlapalli	Tarlapalli	Mancherial	Mancherial	Telangana	Telangana	18.8345	79.4907	9656
13494729	Teegalpahad	Teegalpahad	Mancherial	Mancherial	Telangana	Telangana	18.8590	79.4892	12656
10468814	Timmapur	Timmapur	Nirmal	Nirmal	Telangana	Telangana	19.0484	78.6414	13485
10527154	Torur	Torur	Mahabubabad	Mahabubabad	Telangana	Telangana	17.5835	79.6586	19100
11038581	Umarkhanguda	Umarkhanguda	Rangareddi	Rangareddi	Telangana	Telangana	17.2655	78.6728	5349
1253744	Uppal Kalan	Uppal Kalan	Medchal Malkajgiri	Medchal Malkajgiri	Telangana	Telangana	17.4058	78.5591	118259
1253644	Utnur	Utnur	Adilabad	Adilabad	Telangana	Telangana	19.3680	78.7761	16005
1253275	Vemalwada	Vemalwada	Rajanna Sircilla	Rajanna Sircilla	Telangana	Telangana	18.4652	78.8689	33706
10490140	Vijayapuri North	Vijayapuri North	Nalgonda District	Nalgonda District	Telangana	Telangana	16.5853	79.3205	15887
1253182	Vikarabad	Vikarabad	Vikarabad	Vikarabad	Telangana	Telangana	17.3381	77.9044	53143
1252956	Wanparti	Wanparti	Wanaparthy	Wanaparthy	Telangana	Telangana	16.3674	78.0689	60949
1252948	Warangal	वरंगल	Hanamkonda	Hanamkonda	Telangana	Telangana	18.0000	79.5833	704570
12519688	Yadagirigutta	Yadagirigutta	Yadadri Bhuvanagiri	Yadadri Bhuvanagiri	Telangana	Telangana	17.5889	78.9434	15232
1445350	Yamjal	Yamjal	Rangareddi	Rangareddi	Telangana	Telangana	17.2694	78.5767	15689
1252745	Yellandu	Yellandu	Bhadradri Kothagudem	Bhadradri Kothagudem	Telangana	Telangana	17.5906	80.3215	43787
1252743	Yellareddi	Yellareddi	Kamareddy	Kamareddy	Telangana	Telangana	18.1943	78.0178	14923
10525096	Yenugonda	Yenugonda	Mahbubnagar	Mahbubnagar	Telangana	Telangana	16.7567	78.0357	10611
1252699	Zahirabad	Zahirabad	Sangareddy	Sangareddy	Telangana	Telangana	17.6814	77.6074	71166
1279290	Agartala	अगरतला	West Tripura	West Tripura	Tripura	Tripura	23.8361	91.2794	400004
1278897	Amarpur	Amarpur	Gomati	Gomati	Tripura	Tripura	23.5257	91.6588	11906
1278842	Ambasa	Ambasa	Dhalai	Dhalai	Tripura	Tripura	23.9360	91.8544	16285
13494743	Anandanagar	Anandanagar	West Tripura	West Tripura	Tripura	Tripura	23.8087	91.3130	13814
13494742	Bankimnagar	Bankimnagar	West Tripura	West Tripura	Tripura	Tripura	23.8187	91.4313	11949
1276938	Barjala	Barjala	Sepahijala	Sepahijala	Tripura	Tripura	23.6182	91.3560	17998
1276502	Belonia	Belonia	South Tripura	South Tripura	Tripura	Tripura	23.2518	91.4541	19996
1275484	Bisalgarh	Bisalgarh	Sepahijala	Sepahijala	Tripura	Tripura	23.6760	91.2832	21085
13494737	Briddhanagar	Briddhanagar	West Tripura	West Tripura	Tripura	Tripura	23.8445	91.3514	7041
13494735	Chandigarh	Chandigarh	Sepahijala	Sepahijala	Tripura	Tripura	23.5021	91.3371	5607
13494749	Charipara	Charipara	West Tripura	West Tripura	Tripura	Tripura	23.8091	91.2481	19598
1272852	Dharmanagar	Dharmanagar	North Tripura	North Tripura	Tripura	Tripura	24.3667	92.1667	40595
1272845	Dharmaragar	Dharmaragar	North Tripura	North Tripura	Tripura	Tripura	24.3491	92.1314	8761
13494748	Dukli	Dukli	West Tripura	West Tripura	Tripura	Tripura	23.7984	91.2964	16941
1271896	Fatikrai	Fatikrai	Unakoti	Unakoti	Tripura	Tripura	24.1832	92.0180	5371
13494739	Fulkumari	Fulkumari	Gomati	Gomati	Tripura	Tripura	23.5230	91.5048	11160
13494741	Gakulnagar	Gakulnagar	Sepahijala	Sepahijala	Tripura	Tripura	23.7116	91.2571	11369
13494745	Gandhigram	Gandhigram	West Tripura	West Tripura	Tripura	Tripura	23.8920	91.2816	14572
1268622	Kailashahar	Kailashahar	Unakoti	Unakoti	Tripura	Tripura	24.3320	92.0039	22405
1268271	Kamalpur	कमलपुर	Dhalai	Dhalai	Tripura	Tripura	24.1959	91.8344	10872
12523341	Kanchanpur	Kanchanpur	North Tripura	North Tripura	Tripura	Tripura	24.0359	92.1996	15341
1266649	Khowai	Khowai	Khowai	Khowai	Tripura	Tripura	24.0796	91.5997	20046
11185730	Kumarghat	Kumarghat	Unakoti	Unakoti	Tripura	Tripura	24.1597	92.0329	13054
13494734	Lebachhara	Lebachhara	Gomati	Gomati	Tripura	Tripura	23.3957	91.7338	5273
13494747	Madhuban	Madhuban	West Tripura	West Tripura	Tripura	Tripura	23.7815	91.2858	16579
1263650	Manoharpur	Manoharpur	Sepahijala	Sepahijala	Tripura	Tripura	23.7215	91.2126	14105
12523338	Manu	Manu	Dhalai	Dhalai	Tripura	Tripura	23.9991	91.9892	8515
13494736	Matarbari	Matarbari	Gomati	Gomati	Tripura	Tripura	23.5068	91.4968	6530
13494738	Narsingarh	Narsingarh	West Tripura	West Tripura	Tripura	Tripura	23.9097	91.2508	7404
12523344	Panisagar	Panisagar	North Tripura	North Tripura	Tripura	Tripura	24.2545	92.1486	14758
13494744	Radhakishorenagar	Radhakishorenagar	West Tripura	West Tripura	Tripura	Tripura	23.8676	91.3427	13866
1259074	Radhakishorepur	Radhakishorepur	Gomati	Gomati	Tripura	Tripura	23.5368	91.4915	9052
1258447	Ranir Bazar	Ranir Bazar	West Tripura	West Tripura	Tripura	Tripura	23.8346	91.3661	13104
1257908	Sabroom	सबरूम	South Tripura	South Tripura	Tripura	Tripura	23.0015	91.7243	7142
12523315	Santirbazar	Santirbazar	South Tripura	South Tripura	Tripura	Tripura	23.3123	91.5613	11921
1255791	Sonamura	Sonamura	Sepahijala	Sepahijala	Tripura	Tripura	23.4755	91.2659	11285
13494746	Taranagar	Taranagar	West Tripura	West Tripura	Tripura	Tripura	23.9688	91.3708	15481
12523317	Teliamura	Teliamura	Khowai	Khowai	Tripura	Tripura	23.8417	91.6303	21032
1253987	Udaipur	Udaipur	Gomati	Gomati	Tripura	Tripura	23.5333	91.4833	32758
13494740	Uttar Champamura	Uttar Champamura	West Tripura	West Tripura	Tripura	Tripura	23.8312	91.3399	11359
1279382	Achhnera	Achhnera	Agra	आगरा	Uttar Pradesh	उत्तर प्रदेश	27.1783	77.7567	20532
1279307	Afzalgarh	अफज़लगढ़	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.3937	78.6739	27753
1279259	Agra	आगरा	Agra	आगरा	Uttar Pradesh	उत्तर प्रदेश	27.1833	78.0167	1430055
1279219	Ahraura	Ahraura	Mirzapur	Mirzapur	Uttar Pradesh	उत्तर प्रदेश	25.0158	83.0329	25075
1279134	Akbarpur	अक्बरपुरम्	Ambedkar Nagar	Ambedkar Nagar	Uttar Pradesh	उत्तर प्रदेश	26.4295	82.5343	36865
1279135	Akbarpur	Akbarpur	Kanpur Dehat	Kanpur Dehat	Uttar Pradesh	उत्तर प्रदेश	26.3837	79.9493	18835
1279023	Aliganj	Aliganj	Etah District	Etah District	Uttar Pradesh	उत्तर प्रदेश	27.4936	79.1713	26652
1279017	Aligarh	अलीगढ़	Aligarh	Aligarh	Uttar Pradesh	उत्तर प्रदेश	27.8815	78.0746	753207
1278990	Allahganj	Allahganj	Shajahanpur	Shajahanpur	Uttar Pradesh	उत्तर प्रदेश	27.5454	79.6872	13824
1278921	Amanpur	Amanpur	Kasganj	Kasganj	Uttar Pradesh	उत्तर प्रदेश	27.7122	78.7379	10362
1278867	Ambahta	Ambahta	District Saharanpur	District Saharanpur	Uttar Pradesh	उत्तर प्रदेश	29.8571	77.3358	14303
1278805	Amethi	Amethi	Kheri	Kheri	Uttar Pradesh	उत्तर प्रदेश	28.0167	81.0500	12206
1278806	Amethi	Amethi	Amethi	Amethi	Uttar Pradesh	उत्तर प्रदेश	26.1570	81.8052	13684
1278708	Amroha	Amroha	Amroha	Amroha	Uttar Pradesh	उत्तर प्रदेश	28.9031	78.4698	176253
1278682	Anandnagar	आनन्दनगर	Maharajganj	Maharajganj	Uttar Pradesh	उत्तर प्रदेश	27.1006	83.2716	11220
13645541	Ant	Ant	Sitapur	Sitapur	Uttar Pradesh	उत्तर प्रदेश	27.4431	80.4686	7385
1278515	Antu	Antu	District Pratapgarh	District Pratapgarh	Uttar Pradesh	उत्तर प्रदेश	26.0565	81.9027	8316
1278507	Anupshahr	Anupshahr	Bulandshahr	Bulandshahr	Uttar Pradesh	उत्तर प्रदेश	28.3575	78.2691	25306
1278498	Aonla	Aonla	Bareilly	Bareilly	Uttar Pradesh	उत्तर प्रदेश	28.2740	79.1652	50011
10202136	Asara	Asara	Baghpat	Baghpat	Uttar Pradesh	उत्तर प्रदेश	29.2471	77.3089	15959
1278228	Atarra	Atarra	District Banda	District Banda	Uttar Pradesh	उत्तर प्रदेश	25.2862	80.5716	46168
1278190	Atrauli	Atrauli	Aligarh	Aligarh	Uttar Pradesh	उत्तर प्रदेश	28.0296	78.2857	47512
1278189	Atraulia	अतरौलिया	Azamgarh	Azamgarh	Uttar Pradesh	उत्तर प्रदेश	26.3333	82.9473	11847
1278152	Auraiya	औरया	Auraiya	Auraiya	Uttar Pradesh	उत्तर प्रदेश	26.4652	79.5092	70508
1278142	Auras	Auras	District Unnao	District Unnao	Uttar Pradesh	उत्तर प्रदेश	26.9141	80.5079	6591
1278094	Ayodhya	अयोद्धा	Ayodhya	Ayodhya	Uttar Pradesh	उत्तर प्रदेश	26.7991	82.2047	53293
1278083	Azamgarh	आजमगढ	Azamgarh	Azamgarh	Uttar Pradesh	उत्तर प्रदेश	26.0683	83.1836	116644
1278064	Baberu	Baberu	District Banda	District Banda	Uttar Pradesh	उत्तर प्रदेश	25.5471	80.7044	15607
1278058	Babina	Babina	Jhansi	Jhansi	Uttar Pradesh	उत्तर प्रदेश	25.2395	78.4703	35538
1278052	Babrala	Babrala	Sambhal	Sambhal	Uttar Pradesh	उत्तर प्रदेश	28.2642	78.4056	16670
1278051	Babugarh	बाबुगढ	Hapur	Hapur	Uttar Pradesh	उत्तर प्रदेश	28.7235	77.8468	7156
1278036	Bachhraon	Bachhraon	Amroha	Amroha	Uttar Pradesh	उत्तर प्रदेश	28.9269	78.2346	29232
1278035	Bachhrawan	Bachhrawan	District Raebareli	District Raebareli	Uttar Pradesh	उत्तर प्रदेश	26.4709	81.1158	12809
10438617	Bad	Bad	Mathura	Mathura	Uttar Pradesh	उत्तर प्रदेश	27.4107	77.6922	14559
1276947	Badi	Badi	Sitapur	Sitapur	Uttar Pradesh	उत्तर प्रदेश	27.2664	80.8123	9096
13732932	Baeiapur	बैयपुर	Deoria	Deoria	Uttar Pradesh	उत्तर प्रदेश	26.4727	83.8628	15043
1277882	Baghpat	Baghpat	Baghpat	Baghpat	Uttar Pradesh	उत्तर प्रदेश	28.9448	77.2186	41766
1277841	Bah	बाह	Agra	आगरा	Uttar Pradesh	उत्तर प्रदेश	26.8691	78.5939	15359
1277814	Baheri	Baheri	Bareilly	Bareilly	Uttar Pradesh	उत्तर प्रदेश	28.7742	79.4974	63953
1277808	Bahjoi	बहज़ोई	Sambhal	Sambhal	Uttar Pradesh	उत्तर प्रदेश	28.3950	78.6266	33752
1277799	Bahraigh	Bahraigh	Bahraich	Bahraich	Uttar Pradesh	उत्तर प्रदेश	27.5743	81.5947	182218
1277795	Bahsuma	Bahsuma	Meerut	Meerut	Uttar Pradesh	उत्तर प्रदेश	29.2006	77.9722	11157
1277793	Bahua	Bahua	Fatehpur	फ़तेहपुर	Uttar Pradesh	उत्तर प्रदेश	25.8394	80.6226	10243
1277716	Bajna	Bajna	Mathura	Mathura	Uttar Pradesh	उत्तर प्रदेश	27.8979	77.6784	7673
1277695	Bakewar	बकेवर	District Etawah	District Etawah	Uttar Pradesh	उत्तर प्रदेश	26.6623	79.1762	14217
1277614	Baldev	Baldev	Mathura	Mathura	Uttar Pradesh	उत्तर प्रदेश	27.4068	77.8221	10536
1277525	Balrampur	Balrampur	Balrampur	Balrampur	Uttar Pradesh	उत्तर प्रदेश	27.4295	82.1855	77396
1277409	Banat	बनत	Shamli	Shamli	Uttar Pradesh	उत्तर प्रदेश	29.4636	77.3548	21580
7117985	Banbasa	Banbasa	Uttar Pradesh	उत्तर प्रदेश	Uttar Pradesh	उत्तर प्रदेश	28.9913	80.0761	7138
1277397	Banda	Banda	District Banda	District Banda	Uttar Pradesh	उत्तर प्रदेश	25.4776	80.3349	152218
1277318	Bangarmau	Bangarmau	District Unnao	District Unnao	Uttar Pradesh	उत्तर प्रदेश	26.8912	80.2115	37425
1277238	Bansdih	Bansdih	Ballia	Ballia	Uttar Pradesh	उत्तर प्रदेश	25.8838	84.2183	21457
1277235	Bansgaon	Bansgaon	Gorakhpur	Gorakhpur	Uttar Pradesh	उत्तर प्रदेश	26.5503	83.3450	14282
1277232	Bansi	Bansi	Siddharthnagar	Siddharthnagar	Uttar Pradesh	उत्तर प्रदेश	27.1775	82.9344	39926
1277134	Baragaon	Baragaon	Jhansi	Jhansi	Uttar Pradesh	उत्तर प्रदेश	25.4755	78.7122	8655
1277135	Baragaon	Baragaon	Varanasi	Varanasi	Uttar Pradesh	उत्तर प्रदेश	25.4294	82.8171	11362
1277044	Baraut	Baraut	Baghpat	Baghpat	Uttar Pradesh	उत्तर प्रदेश	29.1020	77.2633	93544
1277013	Bareilly	बरेली	Bareilly	Bareilly	Uttar Pradesh	उत्तर प्रदेश	28.3668	79.4317	745435
1276922	Barkhera Kalan	बरखेड़ा	District Pilibhit	District Pilibhit	Uttar Pradesh	उत्तर प्रदेश	28.4521	79.8066	11209
1276857	Barsana	Barsana	Mathura	Mathura	Uttar Pradesh	उत्तर प्रदेश	27.6480	77.3764	9815
1276736	Basti	Basti	Basti	Basti	Uttar Pradesh	उत्तर प्रदेश	26.7882	82.7162	115115
1276600	Behat	बेहत	District Saharanpur	District Saharanpur	Uttar Pradesh	उत्तर प्रदेश	30.1718	77.6139	18223
1276574	Bela	Bela	District Pratapgarh	District Pratapgarh	Uttar Pradesh	उत्तर प्रदेश	25.9206	81.9963	73992
1276463	Beniganj	Beniganj	Hardoi	Hardoi	Uttar Pradesh	उत्तर प्रदेश	27.2929	80.4436	10418
1276419	Beswan	Beswan	Aligarh	Aligarh	Uttar Pradesh	उत्तर प्रदेश	27.6379	77.8802	5897
1276381	Bewar	Bewar	Mainpuri	Mainpuri	Uttar Pradesh	उत्तर प्रदेश	27.2187	79.2976	23280
1276335	Bhadohi	भदोही	Bhadohi	Bhadohi	Uttar Pradesh	उत्तर प्रदेश	25.3953	82.5703	78568
1276275	Bhagwantnagar	Bhagwantnagar	District Unnao	District Unnao	Uttar Pradesh	उत्तर प्रदेश	26.2238	80.7575	6596
1276103	Bharthana	भरथना	District Etawah	District Etawah	Uttar Pradesh	उत्तर प्रदेश	26.7523	79.2218	41055
1276095	Bharwari	Bharwari	Kaushambi District	Kaushambi District	Uttar Pradesh	उत्तर प्रदेश	25.5608	81.4916	16411
1275921	Bhinga	भिंगा	Shrawasti	Shrawasti	Uttar Pradesh	उत्तर प्रदेश	27.7028	81.9343	22016
1275849	Bhongaon	Bhongaon	Mainpuri	Mainpuri	Uttar Pradesh	उत्तर प्रदेश	27.2552	79.1812	29911
1275732	Bidhuna	Bidhuna	Auraiya	Auraiya	Uttar Pradesh	उत्तर प्रदेश	26.8017	79.5083	27158
1275722	Bighapur Khurd	Bighapur Khurd	District Unnao	District Unnao	Uttar Pradesh	उत्तर प्रदेश	26.3473	80.6570	6409
1275679	Bijnor	बिजनोर	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.3730	78.1364	84593
1275661	Bikapur	Bikapur	Ayodhya	Ayodhya	Uttar Pradesh	उत्तर प्रदेश	26.5953	82.1327	13177
1275646	Bilari	Bilari	Moradabad	Moradabad	Uttar Pradesh	उत्तर प्रदेश	28.6215	78.8036	29666
1275645	Bilariaganj	Bilariaganj	Azamgarh	Azamgarh	Uttar Pradesh	उत्तर प्रदेश	26.1959	83.2269	13244
1275634	Bilaspur	Bilaspur	District Rampur	District Rampur	Uttar Pradesh	उत्तर प्रदेश	28.8865	79.2703	39873
1275635	Bilaspur	Bilaspur	Gautam Buddha Nagar	Gautam Buddha Nagar	Uttar Pradesh	उत्तर प्रदेश	28.3913	77.6242	8036
1275618	Bilgram	Bilgram	Hardoi	Hardoi	Uttar Pradesh	उत्तर प्रदेश	27.1751	80.0320	27173
1275614	Bilhaur	Bilhaur	Kanpur	Kanpur	Uttar Pradesh	उत्तर प्रदेश	26.8435	80.0639	19333
1275593	Bilsanda	Bilsanda	District Pilibhit	District Pilibhit	Uttar Pradesh	उत्तर प्रदेश	28.2434	79.9514	15538
1275590	Bilsi	बिल्सी	Budaun	Budaun	Uttar Pradesh	उत्तर प्रदेश	28.1294	78.9109	26320""",
        """1275589	Bilthra	Bilthra	Ballia	Ballia	Uttar Pradesh	उत्तर प्रदेश	26.1271	83.8915	17228
1275572	Bindki	Bindki	Fatehpur	फ़तेहपुर	Uttar Pradesh	उत्तर प्रदेश	26.0361	80.5762	36058
1275481	Bisalpur	बीसलपुर	District Pilibhit	District Pilibhit	Uttar Pradesh	उत्तर प्रदेश	28.2925	79.8047	68355
1275476	Bisauli	Bisauli	Budaun	Budaun	Uttar Pradesh	उत्तर प्रदेश	28.3077	78.9368	32154
1275474	Bisenda Buzurg	Bisenda Buzurg	District Banda	District Banda	Uttar Pradesh	उत्तर प्रदेश	25.4035	80.6189	11100
1264435	Bishunpur Urf Maharajganj	Bishunpur Urf Maharajganj	Azamgarh	Azamgarh	Uttar Pradesh	उत्तर प्रदेश	26.2591	83.1164	7499
10269870	Bisokhar	Bisokhar	Ghaziabad	Ghaziabad	Uttar Pradesh	उत्तर प्रदेश	28.8515	77.5842	14332
1275435	Biswan	Biswan	Sitapur	Sitapur	Uttar Pradesh	उत्तर प्रदेश	27.4958	80.9962	52516
1275426	Bithur	Bithur	Kanpur	Kanpur	Uttar Pradesh	उत्तर प्रदेश	26.6066	80.2710	10602
1275163	Budaun	बदांयू	Budaun	Budaun	Uttar Pradesh	उत्तर प्रदेश	28.0381	79.1267	161555
1275152	Budhana	बुधना	Muzaffarnagar	Muzaffarnagar	Uttar Pradesh	उत्तर प्रदेश	29.2880	77.4753	35442
1275120	Bulandshahr	बुलंदशहर	Bulandshahr	Bulandshahr	Uttar Pradesh	उत्तर प्रदेश	28.4039	77.8577	198612
1267919	Captainganj	Captainganj	Kushinagar	Kushinagar	Uttar Pradesh	उत्तर प्रदेश	26.9264	83.7133	12299
1274927	Chail	Chail	Kaushambi District	Kaushambi District	Uttar Pradesh	उत्तर प्रदेश	25.4265	81.6320	8407
1274900	Chakia	Chakia	Chandauli District	Chandauli District	Uttar Pradesh	उत्तर प्रदेश	25.0489	83.2215	14999
1274770	Chandauli	चंदौली	Chandauli District	Chandauli District	Uttar Pradesh	उत्तर प्रदेश	25.2580	83.2682	25035
1274714	Chandpur	Chandpur	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.1349	78.2719	73555
1274767	Chanduasi	Chanduasi	Sambhal	Sambhal	Uttar Pradesh	उत्तर प्रदेश	28.4518	78.7828	112635
1274574	Charkhari	Charkhari	Mahoba	Mahoba	Uttar Pradesh	उत्तर प्रदेश	25.4030	79.7488	24881
1274560	Charthawal	Charthawal	Muzaffarnagar	Muzaffarnagar	Uttar Pradesh	उत्तर प्रदेश	29.5469	77.5944	19942
1274351	Chhaprauli	Chhaprauli	Baghpat	Baghpat	Uttar Pradesh	उत्तर प्रदेश	29.2099	77.1745	19224
1274346	Chharra	Chharra	Aligarh	Aligarh	Uttar Pradesh	उत्तर प्रदेश	27.9247	78.4010	24535
1274343	Chhata	Chhata	Mathura	Mathura	Uttar Pradesh	उत्तर प्रदेश	27.7237	77.5081	21260
1274315	Chhibramau	Chhibramau	Kannauj	Kannauj	Uttar Pradesh	उत्तर प्रदेश	27.1487	79.5008	57071
1441210	Chhutmalpur	छुटमलपुर	District Saharanpur	District Saharanpur	Uttar Pradesh	उत्तर प्रदेश	30.0321	77.7533	11127
1274195	Chillupar	बड़हलगंज	Gorakhpur	Gorakhpur	Uttar Pradesh	उत्तर प्रदेश	26.2822	83.5064	20518
1274099	Chirgaon	चिरगाँव	Jhansi	Jhansi	Uttar Pradesh	उत्तर प्रदेश	25.5720	78.8143	14147
1267629	Chitrakoot Dham	Chitrakoot Dham	Chitrakoot	Chitrakoot	Uttar Pradesh	उत्तर प्रदेश	25.2147	80.9164	23316
1273993	Chopan	चोपन	Sonbhadra	Sonbhadra	Uttar Pradesh	उत्तर प्रदेश	24.5195	83.0229	13585
1273923	Chunar	Chunar	Mirzapur	Mirzapur	Uttar Pradesh	उत्तर प्रदेश	25.1278	82.8821	36459
1273850	Colonelganj	कर्नलगंज	Gonda	Gonda	Uttar Pradesh	उत्तर प्रदेश	27.1343	81.6987	25503
1273724	Dadri	Dadri	Gautam Buddha Nagar	Gautam Buddha Nagar	Uttar Pradesh	उत्तर प्रदेश	28.5526	77.5540	70609
1273637	Dalmau	डलमऊ	District Raebareli	District Raebareli	Uttar Pradesh	उत्तर प्रदेश	26.0648	81.0298	11432
1273534	Dankaur	दंकौर	Gautam Buddha Nagar	Gautam Buddha Nagar	Uttar Pradesh	उत्तर प्रदेश	28.3512	77.5551	13020
1273416	Dasna	Dasna	Ghaziabad	Ghaziabad	Uttar Pradesh	उत्तर प्रदेश	28.6774	77.5225	27926
1273409	Dataganj	Dataganj	Budaun	Budaun	Uttar Pradesh	उत्तर प्रदेश	28.0253	79.4082	24562
1273371	Daurala	Daurala	Meerut	Meerut	Uttar Pradesh	उत्तर प्रदेश	29.1134	77.7047	10915
1273265	Deoband	देवबंद	District Saharanpur	District Saharanpur	Uttar Pradesh	उत्तर प्रदेश	29.6950	77.6796	88171
1273206	Deoranian	Deoranian	Bareilly	Bareilly	Uttar Pradesh	उत्तर प्रदेश	28.6299	79.4765	19788
1273193	Deoria	देवरिया	Deoria	Deoria	Uttar Pradesh	उत्तर प्रदेश	26.5017	83.7794	129570
1273077	Dewa	देवा	Bara Banki	Bara Banki	Uttar Pradesh	उत्तर प्रदेश	27.0362	81.1669	14375
1273002	Dhampur	Dhampur	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.3088	78.5108	49973
1272983	Dhanaura	Dhanaura	Amroha	Amroha	Uttar Pradesh	उत्तर प्रदेश	28.9591	78.2563	28285
1272802	Dhaurahra	Dhaurahra	Kheri	Kheri	Uttar Pradesh	उत्तर प्रदेश	27.9981	81.0897	20098
1272653	Dibai	Dibai	Bulandshahr	Bulandshahr	Uttar Pradesh	उत्तर प्रदेश	28.2085	78.2617	37873
8432847	Dih	Dih	District Raebareli	District Raebareli	Uttar Pradesh	उत्तर प्रदेश	26.1426	81.4086	7267
1272446	Dohrighat	Dohrighat	Mau	Mau	Uttar Pradesh	उत्तर प्रदेश	26.2722	83.5092	11180
1272358	Dostpur	दोस्तपुर	District Sultanpur	District Sultanpur	Uttar Pradesh	उत्तर प्रदेश	26.2749	82.4709	12688
1272302	Dudhi	Dudhi	Sonbhadra	Sonbhadra	Uttar Pradesh	उत्तर प्रदेश	24.2136	83.2407	12742
1271992	Etah	एटा	Etah District	Etah District	Uttar Pradesh	उत्तर प्रदेश	27.5588	78.6569	131023
1271987	Etawah	Etawah	District Etawah	District Etawah	Uttar Pradesh	उत्तर प्रदेश	26.7762	79.0213	257448
1269646	Etmadpur	Etmadpur	Agra	आगरा	Uttar Pradesh	उत्तर प्रदेश	27.2354	78.1983	22697
1271956	Farah	Farah	Mathura	Mathura	Uttar Pradesh	उत्तर प्रदेश	27.3208	77.7618	9236
1271948	Faridnagar	Faridnagar	Ghaziabad	Ghaziabad	Uttar Pradesh	उत्तर प्रदेश	28.7692	77.6293	11371
1271947	Faridpur	Faridpur	Bareilly	Bareilly	Uttar Pradesh	उत्तर प्रदेश	28.2100	79.5415	71783
1271942	Farrukhabad	Farrukhabad	Ferrukhabad	Ferrukhabad	Uttar Pradesh	उत्तर प्रदेश	27.3913	79.5793	241152
1271936	Fatehabad	Fatehabad	Agra	आगरा	Uttar Pradesh	उत्तर प्रदेश	27.0265	78.3027	21957
1271929	Fatehganj West	Fatehganj West	Bareilly	Bareilly	Uttar Pradesh	उत्तर प्रदेश	28.4662	79.3066	23810
1271925	Fatehgarh	फतेहगढ	Ferrukhabad	Ferrukhabad	Uttar Pradesh	उत्तर प्रदेश	27.3641	79.6311	14847
1271911	Fatehpur	फ़तेहपुर	Bara Banki	Bara Banki	Uttar Pradesh	उत्तर प्रदेश	27.1728	81.2106	34010
1271912	Fatehpur	फ़तेहपुर	Fatehpur	फ़तेहपुर	Uttar Pradesh	उत्तर प्रदेश	25.9277	80.8127	166480
1271902	Fatehpur Chaurasi	Fatehpur Chaurasi	District Unnao	District Unnao	Uttar Pradesh	उत्तर प्रदेश	26.7892	80.2655	5931
1271900	Fatehpur Sikri	फ़तेहपुर सीकरी	Agra	आगरा	Uttar Pradesh	उत्तर प्रदेश	27.0937	77.6600	30026
1271885	Firozabad	Firozabad	Firozabad	Firozabad	Uttar Pradesh	उत्तर प्रदेश	27.1509	78.3978	306409
1271976	Fyzabad	Fyzabad	Ayodhya	Ayodhya	Uttar Pradesh	उत्तर प्रदेश	26.7755	82.1502	153047
1271780	Gajraula	Gajraula	Amroha	Amroha	Uttar Pradesh	उत्तर प्रदेश	28.8457	78.2396	50380
1271644	Gangoh	Gangoh	District Saharanpur	District Saharanpur	Uttar Pradesh	उत्तर प्रदेश	29.7800	77.2635	59519
1272207	Ganj Dundwara	Ganj Dundwara	Kasganj	Kasganj	Uttar Pradesh	उत्तर प्रदेश	27.7331	78.9412	46314
1271616	Ganj Muradabad	Ganj Muradabad	District Unnao	District Unnao	Uttar Pradesh	उत्तर प्रदेश	26.9573	80.1840	9970
1271582	Garautha	गरौठा	Jhansi	Jhansi	Uttar Pradesh	उत्तर प्रदेश	25.5719	79.2976	9489
1271551	Garhi Pukhta	Garhi Pukhta	Shamli	Shamli	Uttar Pradesh	उत्तर प्रदेश	29.5498	77.3088	13381
1271543	Garhmuktesar	Garhmuktesar	Hapur	Hapur	Uttar Pradesh	उत्तर प्रदेश	28.7873	78.1021	37043
1271458	Gauriganj	गौरीगंज	Amethi	Amethi	Uttar Pradesh	उत्तर प्रदेश	26.2081	81.6929	390395
1271444	Gawan	Gawan	Sambhal	Sambhal	Uttar Pradesh	उत्तर प्रदेश	28.4197	78.3519	8744
1271345	Ghatampur	Ghatampur	Kanpur	Kanpur	Uttar Pradesh	उत्तर प्रदेश	26.1527	80.1680	40435
1271308	Ghaziabad	ग़ाज़ियाबाद	Ghaziabad	Ghaziabad	Uttar Pradesh	उत्तर प्रदेश	28.6654	77.4391	1199191
1271306	Ghazipur	Ghazipur	Ghazipur	Ghazipur	Uttar Pradesh	उत्तर प्रदेश	25.5833	83.5853	103095
1271295	Ghiror	Ghiror	Mainpuri	Mainpuri	Uttar Pradesh	उत्तर प्रदेश	27.1891	78.7931	14011
1271264	Ghorawal	Ghorawal	Sonbhadra	Sonbhadra	Uttar Pradesh	उत्तर प्रदेश	24.7546	82.7797	7492
1271259	Ghosi	घोसी	Mau	Mau	Uttar Pradesh	उत्तर प्रदेश	26.1059	83.5393	39138
1271078	Gohand	Gohand	District Hamirpur	District Hamirpur	Uttar Pradesh	उत्तर प्रदेश	25.6987	79.5457	7286
1271052	Gola Bazar	Gola Bazar	Gorakhpur	Gorakhpur	Uttar Pradesh	उत्तर प्रदेश	26.3446	83.3530	10936
1271049	Gola Gokarannath	Gola Gokarannath	Kheri	Kheri	Uttar Pradesh	उत्तर प्रदेश	28.0784	80.4705	58986
1270996	Gonda City	Gonda City	Gonda	Gonda	Uttar Pradesh	उत्तर प्रदेश	27.1318	81.9533	133583
1270951	Gopamau	Gopamau	Hardoi	Hardoi	Uttar Pradesh	उत्तर प्रदेश	27.5347	80.2851	13581
1270927	Gorakhpur	गोरखपुर	Gorakhpur	Gorakhpur	Uttar Pradesh	उत्तर प्रदेश	26.7663	83.3689	674246
1270890	Goshainganj	Goshainganj	Lucknow District	Lucknow District	Uttar Pradesh	उत्तर प्रदेश	26.7679	81.1075	9537
1270895	Goshainganj	Goshainganj	Ayodhya	Ayodhya	Uttar Pradesh	उत्तर प्रदेश	26.5711	82.3809	13176
10752572	Got	Got	Moradabad	Moradabad	Uttar Pradesh	उत्तर प्रदेश	28.8511	78.8363	6599
1270863	Govardhan	Govardhan	Mathura	Mathura	Uttar Pradesh	उत्तर प्रदेश	27.4966	77.4626	20044
6954929	Greater Noida	ग्रेटर नोएडा	Gautam Buddha Nagar	Gautam Buddha Nagar	Uttar Pradesh	उत्तर प्रदेश	28.4962	77.5360	293908
1270759	Gulaothi	Gulaothi	Bulandshahr	Bulandshahr	Uttar Pradesh	उत्तर प्रदेश	28.5894	77.7932	46647
1270674	Gunnaur	Gunnaur	Sambhal	Sambhal	Uttar Pradesh	उत्तर प्रदेश	28.2400	78.4399	20980
1270619	Gursahaiganj	Gursahaiganj	Kannauj	Kannauj	Uttar Pradesh	उत्तर प्रदेश	27.1152	79.7317	40214
1270618	Gursarai	Gursarai	Jhansi	Jhansi	Uttar Pradesh	उत्तर प्रदेश	25.6168	79.1805	25191
1270576	Gyanpur	Gyanpur	Bhadohi	Bhadohi	Uttar Pradesh	उत्तर प्रदेश	25.3327	82.4664	200000
1270509	Haldaur	Haldaur	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.2899	78.2844	18686
1270455	Hamirpur	Hamirpur	District Hamirpur	District Hamirpur	Uttar Pradesh	उत्तर प्रदेश	25.9553	80.1484	34144
1270437	Handia	Handia	Prayagraj	Prayagraj	Uttar Pradesh	उत्तर प्रदेश	25.3638	82.1865	17861
1270393	Hapur	Hapur	Hapur	Hapur	Uttar Pradesh	उत्तर प्रदेश	28.7298	77.7807	242920
1270391	Haraiya	Haraiya	Basti	Basti	Uttar Pradesh	उत्तर प्रदेश	26.7948	82.4644	9000
1270370	Hardoi	Hardoi	Hardoi	Hardoi	Uttar Pradesh	उत्तर प्रदेश	27.3949	80.1316	122635
1270364	Harduaganj	Harduaganj	Aligarh	Aligarh	Uttar Pradesh	उत्तर प्रदेश	27.9436	78.1579	12328
1270251	Hasanpur	Hasanpur	Amroha	Amroha	Uttar Pradesh	उत्तर प्रदेश	28.7225	78.2844	57481
1270237	Hastinapur	Hastinapur	Meerut	Meerut	Uttar Pradesh	उत्तर प्रदेश	29.1604	78.0076	24093
1270232	Hata	Hata	Kushinagar	Kushinagar	Uttar Pradesh	उत्तर प्रदेश	26.7412	83.7453	12050
1270216	Hathras	Hathras	Hathras	Hathras	Uttar Pradesh	उत्तर प्रदेश	27.5955	78.0520	126882
1269809	Iglas	Iglas	Aligarh	Aligarh	Uttar Pradesh	उत्तर प्रदेश	27.7110	77.9397	13746
1269805	Ikauna	Ikauna	Shrawasti	Shrawasti	Uttar Pradesh	उत्तर प्रदेश	27.5310	81.9692	14217
1269752	Indergarh	Indergarh	Kannauj	Kannauj	Uttar Pradesh	उत्तर प्रदेश	26.9352	79.6712	17366
1269670	Islamnagar	Islamnagar	Budaun	Budaun	Uttar Pradesh	उत्तर प्रदेश	28.3290	78.7252	29144
1269652	Itaunja	Itaunja	Lucknow District	Lucknow District	Uttar Pradesh	उत्तर प्रदेश	27.0835	80.8967	6726
1269574	Jagdishpur	Jagdishpur	District Unnao	District Unnao	Uttar Pradesh	उत्तर प्रदेश	26.7497	80.5451	31029
1269567	Jagnair	Jagnair	Agra	आगरा	Uttar Pradesh	उत्तर प्रदेश	26.8636	77.6023	10023
1269555	Jahanabad	Jahanabad	District Pilibhit	District Pilibhit	Uttar Pradesh	उत्तर प्रदेश	28.6303	79.7182	13617
1269551	Jahangirabad	Jahangirabad	Bulandshahr	Bulandshahr	Uttar Pradesh	उत्तर प्रदेश	28.4055	78.1059	57363
1269548	Jahangirpur	Jahangirpur	Gautam Buddha Nagar	Gautam Buddha Nagar	Uttar Pradesh	उत्तर प्रदेश	28.1792	77.7050	10042
1269525	Jainpur	जियानपुर	Azamgarh	Azamgarh	Uttar Pradesh	उत्तर प्रदेश	26.1539	83.3350	11674
1269509	Jais	Jais	Amethi	Amethi	Uttar Pradesh	उत्तर प्रदेश	26.2649	81.5486	25726
1269446	Jalalabad	Jalalabad	Shamli	Shamli	Uttar Pradesh	उत्तर प्रदेश	29.6185	77.4391	25302
1269447	Jalalabad	Jalalabad	Shajahanpur	Shajahanpur	Uttar Pradesh	उत्तर प्रदेश	27.7263	79.6552	35051
1269441	Jalali	Jalali	Aligarh	Aligarh	Uttar Pradesh	उत्तर प्रदेश	27.8668	78.2527	18177
1269435	Jalalpur	Jalalpur	Ambedkar Nagar	Ambedkar Nagar	Uttar Pradesh	उत्तर प्रदेश	26.3116	82.7386	31388
1269422	Jalaun	Jalaun	District Jalaun	District Jalaun	Uttar Pradesh	उत्तर प्रदेश	26.1451	79.3366	55299
1269415	Jalesar	Jalesar	Etah District	Etah District	Uttar Pradesh	उत्तर प्रदेश	27.4732	78.3031	38614
1269227	Jansath	Jansath	Muzaffarnagar	Muzaffarnagar	Uttar Pradesh	उत्तर प्रदेश	29.3250	77.8504	19467
1269183	Jarwal	Jarwal	Bahraich	Bahraich	Uttar Pradesh	उत्तर प्रदेश	27.1629	81.5418	17576
1269165	Jasrana	Jasrana	Firozabad	Firozabad	Uttar Pradesh	उत्तर प्रदेश	27.2359	78.6524	9883
1269158	Jaswantnagar	जसवंतनगर	District Etawah	District Etawah	Uttar Pradesh	उत्तर प्रदेश	26.8827	78.9026	27777
1269135	Jaunpur	जौनपुर	Jaunpur	Jaunpur	Uttar Pradesh	उत्तर प्रदेश	25.7536	82.6869	169572
1269056	Jewar	Jewar	Gautam Buddha Nagar	Gautam Buddha Nagar	Uttar Pradesh	उत्तर प्रदेश	28.1220	77.5573	29316
1269019	Jhalu	Jhalu	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.3361	78.2261	20356
1269006	Jhansi	Jhansi	Jhansi	Jhansi	Uttar Pradesh	उत्तर प्रदेश	25.4589	78.5799	412927
1268962	Jhinjhak	Jhinjhak	Kanpur Dehat	Kanpur Dehat	Uttar Pradesh	उत्तर प्रदेश	26.5609	79.7342	23499
1268961	Jhinjhana	Jhinjhana	Shamli	Shamli	Uttar Pradesh	उत्तर प्रदेश	29.5212	77.2247	19711
1268929	Jhusi	Jhusi	Prayagraj	Prayagraj	Uttar Pradesh	उत्तर प्रदेश	25.4374	81.9055	16642
1268739	Kabrai	Kabrai	Mahoba	Mahoba	Uttar Pradesh	उत्तर प्रदेश	25.4028	79.9997	24771
1268722	Kachhwa	Kachhwa	Mirzapur	Mirzapur	Uttar Pradesh	उत्तर प्रदेश	25.2062	82.7144	15381
1268686	Kadaura	Kadaura	District Jalaun	District Jalaun	Uttar Pradesh	उत्तर प्रदेश	25.9854	79.8384	13784
1268677	Kadipur	Kadipur	District Sultanpur	District Sultanpur	Uttar Pradesh	उत्तर प्रदेश	26.1678	82.3703	7472
1268616	Kaimganj	कायमगंज	Ferrukhabad	Ferrukhabad	Uttar Pradesh	उत्तर प्रदेश	27.5544	79.3353	32858
1268601	Kairana	कैराना	Shamli	Shamli	Uttar Pradesh	उत्तर प्रदेश	29.3954	77.2054	80432
1268545	Kakori	Kakori	Lucknow District	Lucknow District	Uttar Pradesh	उत्तर प्रदेश	26.8680	80.7857	18332
1268540	Kakrala	Kakrala	Budaun	Budaun	Uttar Pradesh	उत्तर प्रदेश	27.8927	79.1945	35690
1268399	Kalinagar	Kalinagar	District Pilibhit	District Pilibhit	Uttar Pradesh	उत्तर प्रदेश	28.6202	80.0815	10728
1268325	Kalpi	Kalpi	District Jalaun	District Jalaun	Uttar Pradesh	उत्तर प्रदेश	26.1167	79.7333	44339
1268276	Kamalganj	Kamalganj	Ferrukhabad	Ferrukhabad	Uttar Pradesh	उत्तर प्रदेश	27.2618	79.6313	16222
1268215	Kampil	कंपिला	Ferrukhabad	Ferrukhabad	Uttar Pradesh	उत्तर प्रदेश	27.6127	79.2769	9200
1268138	Kandhla	Kandhla	Shamli	Shamli	Uttar Pradesh	उत्तर प्रदेश	29.3210	77.2710	43387
1268011	Kannauj	कनौज	Kannauj	Kannauj	Uttar Pradesh	उत्तर प्रदेश	27.0552	79.9188	76714""",
        """1267995	Kanpur	कानपुर	Kanpur	Kanpur	Uttar Pradesh	उत्तर प्रदेश	26.4652	80.3498	2823249
13645699	Kanpur Cantonment	Kanpur Cantonment	Kanpur	Kanpur	Uttar Pradesh	उत्तर प्रदेश	26.4594	80.3751	108534
1267979	Kant	Kant	Shajahanpur	Shajahanpur	Uttar Pradesh	उत्तर प्रदेश	27.8105	79.7918	24430
1267972	Kanth	Kanth	Moradabad	Moradabad	Uttar Pradesh	उत्तर प्रदेश	29.0594	78.6295	24883
1267827	Karari	Karari	Kaushambi District	Kaushambi District	Uttar Pradesh	उत्तर प्रदेश	25.4524	81.4267	14403
1267772	Karhal	Karhal	Mainpuri	Mainpuri	Uttar Pradesh	उत्तर प्रदेश	27.0009	78.9394	26693
1267588	Kasganj	कस्गञ्ज	Kasganj	Kasganj	Uttar Pradesh	उत्तर प्रदेश	27.8088	78.6458	99462
1267449	Katra	Katra	Shrawasti	Shrawasti	Uttar Pradesh	उत्तर प्रदेश	27.5087	82.0264	6853
1267297	Kemri	केमरी	District Rampur	District Rampur	Uttar Pradesh	उत्तर प्रदेश	28.8067	79.2048	26726
1267202	Khada	Khada	Kushinagar	Kushinagar	Uttar Pradesh	उत्तर प्रदेश	27.1833	83.8833	16350
1267190	Khaga	Khaga	Fatehpur	फ़तेहपुर	Uttar Pradesh	उत्तर प्रदेश	25.7721	81.1039	13338
1267185	Khailar	Khailar	Jhansi	Jhansi	Uttar Pradesh	उत्तर प्रदेश	25.3413	78.5313	13334
1267182	Khair	खैर	Aligarh	Aligarh	Uttar Pradesh	उत्तर प्रदेश	27.9419	77.8424	30173
1267175	Khairabad	खैराबाद	Sitapur	Sitapur	Uttar Pradesh	उत्तर प्रदेश	27.5270	80.7546	42125
1267173	Khairagarh	Khairagarh	Agra	आगरा	Uttar Pradesh	उत्तर प्रदेश	26.9435	77.8182	20095
1267115	Khalilabad	Khalilabad	Sant Kabir Nagar	Sant Kabir Nagar	Uttar Pradesh	उत्तर प्रदेश	26.7727	83.0718	45321
1267014	Khanpur	Khanpur	Bulandshahr	Bulandshahr	Uttar Pradesh	उत्तर प्रदेश	28.5345	78.0655	14688
1266937	Kharela	खरेला	Mahoba	Mahoba	Uttar Pradesh	उत्तर प्रदेश	25.5428	79.8123	13798
1266926	Khargupur	खरगूपुर	Gonda	Gonda	Uttar Pradesh	उत्तर प्रदेश	27.3761	81.9882	9576
1266892	Kharkhauda	Kharkhauda	Meerut	Meerut	Uttar Pradesh	उत्तर प्रदेश	28.8364	77.7416	13189
1266849	Khatauli	खटौली	Muzaffarnagar	Muzaffarnagar	Uttar Pradesh	उत्तर प्रदेश	29.2784	77.7330	64731
1266794	Khekra	Khekra	Baghpat	Baghpat	Uttar Pradesh	उत्तर प्रदेश	28.8659	77.2841	42408
1266762	Kheri	खीरी	Kheri	Kheri	Uttar Pradesh	उत्तर प्रदेश	27.9035	80.7975	26327
1266640	Khudaganj	Khudaganj	Shajahanpur	Shajahanpur	Uttar Pradesh	उत्तर प्रदेश	28.1461	79.7147	12636
1266607	Khurja	खुर्जा	Bulandshahr	Bulandshahr	Uttar Pradesh	उत्तर प्रदेश	28.2538	77.8554	105909
1266596	Khutar	Khutar	Shajahanpur	Shajahanpur	Uttar Pradesh	उत्तर प्रदेश	28.2031	80.2705	15618
1266516	Kirakat	Kirakat	Jaunpur	Jaunpur	Uttar Pradesh	उत्तर प्रदेश	25.6375	82.9160	14034
1266510	Kiraoli	Kiraoli	Agra	आगरा	Uttar Pradesh	उत्तर प्रदेश	27.1377	77.7852	21024
1266509	Kiratpur	Kiratpur	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.5067	78.2061	60223
1266481	Kishanpur	Kishanpur	Fatehpur	फ़तेहपुर	Uttar Pradesh	उत्तर प्रदेश	25.6423	81.0227	6104
1266477	Kishni	किशनी	Mainpuri	Mainpuri	Uttar Pradesh	उत्तर प्रदेश	27.0249	79.2620	9852
1266461	Kithor	Kithor	Meerut	Meerut	Uttar Pradesh	उत्तर प्रदेश	28.8668	77.9386	25262
1266217	Konch	Konch	District Jalaun	District Jalaun	Uttar Pradesh	उत्तर प्रदेश	25.9945	79.1513	52773
1266164	Kopaganj	Kopaganj	Mau	Mau	Uttar Pradesh	उत्तर प्रदेश	26.0192	83.5663	33539
1266073	Kosi	Kosi	Mathura	Mathura	Uttar Pradesh	उत्तर प्रदेश	27.7945	77.4368	52492
1266050	Kota	कोटा	Sonbhadra	Sonbhadra	Uttar Pradesh	उत्तर प्रदेश	24.4464	83.1306	14632
1265954	Kotra	Kotra	District Jalaun	District Jalaun	Uttar Pradesh	उत्तर प्रदेश	25.8077	79.3091	8534
1265716	Kulpahar	Kulpahar	Mahoba	Mahoba	Uttar Pradesh	उत्तर प्रदेश	25.3201	79.6393	18976
1265632	Kunda	कुंडा	District Pratapgarh	District Pratapgarh	Uttar Pradesh	उत्तर प्रदेश	25.7170	81.5140	24948
1265613	Kundarkhi	कुन्दरकी	Moradabad	Moradabad	Uttar Pradesh	उत्तर प्रदेश	28.6830	78.7856	27197
1265534	Kurara	Kurara	District Hamirpur	District Hamirpur	Uttar Pradesh	उत्तर प्रदेश	25.9805	79.9898	12730
12032137	Kushinagar	Kushinagar	Kushinagar	Kushinagar	Uttar Pradesh	उत्तर प्रदेश	26.7413	83.8869	274403
1265310	Laharpur	Laharpur	Sitapur	Sitapur	Uttar Pradesh	उत्तर प्रदेश	27.7083	80.9026	55911
1265242	Lakhimpur	Lakhimpur	Kheri	Kheri	Uttar Pradesh	उत्तर प्रदेश	27.9482	80.7793	140223
1265234	Lakhna	Lakhna	District Etawah	District Etawah	Uttar Pradesh	उत्तर प्रदेश	26.6482	79.1477	11389
1265169	Lalganj	Lalganj	District Pratapgarh	District Pratapgarh	Uttar Pradesh	उत्तर प्रदेश	25.9318	81.7048	23728
12501265	Lalganj	Lalganj	Azamgarh	Azamgarh	Uttar Pradesh	उत्तर प्रदेश	25.7990	82.9977	23124
1265157	Lalitpur	ललितपुर	Lalitpur	Lalitpur	Uttar Pradesh	उत्तर प्रदेश	24.6901	78.4192	126475
1265053	Lar	Lar	Deoria	Deoria	Uttar Pradesh	उत्तर प्रदेश	26.2039	83.9691	26688
1264989	Lawar Khas	Lawar Khas	Meerut	Meerut	Uttar Pradesh	उत्तर प्रदेश	29.1109	77.7777	19556
1264773	Loni	Loni	Ghaziabad	Ghaziabad	Uttar Pradesh	उत्तर प्रदेश	28.7514	77.2902	516082
1264733	Lucknow	लखनऊ	Lucknow District	Lucknow District	Uttar Pradesh	उत्तर प्रदेश	26.8393	80.9231	2472011
1264643	Machhlishahr	Machhlishahr	Jaunpur	Jaunpur	Uttar Pradesh	उत्तर प्रदेश	25.6856	82.4111	25247
1264569	Madhoganj	Madhoganj	Hardoi	Hardoi	Uttar Pradesh	उत्तर प्रदेश	27.1181	80.1406	10299
1264567	Madhogarh	Madhogarh	District Jalaun	District Jalaun	Uttar Pradesh	उत्तर प्रदेश	26.2752	79.1859	10530
1264504	Maghar	मगहर	Sant Kabir Nagar	Sant Kabir Nagar	Uttar Pradesh	उत्तर प्रदेश	26.7559	83.1277	17011
1264490	Mahaban	Mahaban	Mathura	Mathura	Uttar Pradesh	उत्तर प्रदेश	27.4326	77.7434	9514
1264433	Maharaganj	Maharaganj	Maharajganj	Maharajganj	Uttar Pradesh	उत्तर प्रदेश	27.1446	83.5621	30548
1264434	Maharajganj	Maharajganj	District Raebareli	District Raebareli	Uttar Pradesh	उत्तर प्रदेश	26.3813	81.2744	6442
1264363	Mahmudabad	Mahmudabad	Sitapur	Sitapur	Uttar Pradesh	उत्तर प्रदेश	27.2919	81.1178	45921
1264359	Mahoba	Mahoba	Mahoba	Mahoba	Uttar Pradesh	उत्तर प्रदेश	25.2905	79.8753	89170
1264356	Maholi	महोली	Sitapur	Sitapur	Uttar Pradesh	उत्तर प्रदेश	27.6637	80.4737	19343
10711754	Maholi	Maholi	Sitapur	Sitapur	Uttar Pradesh	उत्तर प्रदेश	27.3753	80.8274	7548
1264351	Mahroni	महरौनी	Lalitpur	Lalitpur	Uttar Pradesh	उत्तर प्रदेश	24.5862	78.7277	8898
1264310	Mailani	Mailani	Kheri	Kheri	Uttar Pradesh	उत्तर प्रदेश	28.2909	80.3438	14212
1264292	Mainpuri	मैनपुरी	Mainpuri	Mainpuri	Uttar Pradesh	उत्तर प्रदेश	27.2286	79.0288	94619
1264085	Malihabad	Malihabad	Lucknow District	Lucknow District	Uttar Pradesh	उत्तर प्रदेश	26.9222	80.7108	16649
1263879	Mandawar	Mandawar	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.4866	78.1273	21339
1263730	Maniar	Maniar	Ballia	Ballia	Uttar Pradesh	उत्तर प्रदेश	25.9855	84.1723	20462
1263715	Manikpur	Manikpur	Chitrakoot	Chitrakoot	Uttar Pradesh	उत्तर प्रदेश	25.0608	81.0996	14415
1263691	Manjhanpur	मंझनपुर	Kaushambi District	Kaushambi District	Uttar Pradesh	उत्तर प्रदेश	25.5305	81.3757	16939
1263677	Mankapur	Mankapur	Gonda	Gonda	Uttar Pradesh	उत्तर प्रदेश	27.0519	82.2296	9746
1263567	Marahra	Marahra	Etah District	Etah District	Uttar Pradesh	उत्तर प्रदेश	27.7368	78.5689	18873
1263523	Mariahu	Mariahu	Jaunpur	Jaunpur	Uttar Pradesh	उत्तर प्रदेश	25.6040	82.6038	22248
1263384	Mataundh	Mataundh	District Banda	District Banda	Uttar Pradesh	उत्तर प्रदेश	25.4359	80.1565	8591
1263364	Mathura	मथुरा	Mathura	Mathura	Uttar Pradesh	उत्तर प्रदेश	27.5035	77.6722	330511
1263311	Mau	मऊ	Mau	Mau	Uttar Pradesh	उत्तर प्रदेश	25.9417	83.5611	246050
1263306	Mau Aimma	मऊ आइमा	Prayagraj	Prayagraj	Uttar Pradesh	उत्तर प्रदेश	25.6952	81.9234	20123
1263303	Maudaha	मौदहा	District Hamirpur	District Hamirpur	Uttar Pradesh	उत्तर प्रदेश	25.6831	80.1142	37844
1263291	Mauranwan	Mauranwan	District Unnao	District Unnao	Uttar Pradesh	उत्तर प्रदेश	26.4288	80.8801	14916
1263275	Mawana	मवना	Meerut	Meerut	Uttar Pradesh	उत्तर प्रदेश	29.1029	77.9220	76973
1263214	Meerut	मीरत	Meerut	Meerut	Uttar Pradesh	उत्तर प्रदेश	28.9800	77.7064	1223184
1263189	Mehnagar	मेहनगर	Azamgarh	Azamgarh	Uttar Pradesh	उत्तर प्रदेश	25.8789	83.1161	14897
1263185	Mehndawal	Mehndawal	Sant Kabir Nagar	Sant Kabir Nagar	Uttar Pradesh	उत्तर प्रदेश	26.9758	83.1099	25495
1263051	Milak	मिलक	District Rampur	District Rampur	Uttar Pradesh	उत्तर प्रदेश	28.6103	79.1700	28505
1263022	Miranpur	Miranpur	Muzaffarnagar	Muzaffarnagar	Uttar Pradesh	उत्तर प्रदेश	29.2903	77.9494	27390
1263021	Miranpur Katra	Miranpur Katra	Shajahanpur	Shajahanpur	Uttar Pradesh	उत्तर प्रदेश	28.0296	79.6678	29626
1263015	Mirganj	Mirganj	Bareilly	Bareilly	Uttar Pradesh	उत्तर प्रदेश	28.5401	79.2082	15335
1262995	Mirzapur	Mirzapur	Mirzapur	Mirzapur	Uttar Pradesh	उत्तर प्रदेश	25.1449	82.5653	220029
1262988	Misrikh	Misrikh	Sitapur	Sitapur	Uttar Pradesh	उत्तर प्रदेश	27.4314	80.5316	15007
8440756	Modinagar	Modinagar	Ghaziabad	Ghaziabad	Uttar Pradesh	उत्तर प्रदेश	28.8306	77.5730	475843
1262928	Mohan	Mohan	District Unnao	District Unnao	Uttar Pradesh	उत्तर प्रदेश	26.7801	80.6750	14709
1262909	Mohanpur	Mohanpur	Shajahanpur	Shajahanpur	Uttar Pradesh	उत्तर प्रदेश	28.2526	80.2450	5596
1262801	Moradabad	Moradabad	Moradabad	Moradabad	Uttar Pradesh	उत्तर प्रदेश	28.8389	78.7768	721139
1262715	Moth	Moth	Jhansi	Jhansi	Uttar Pradesh	उत्तर प्रदेश	25.7260	78.9503	14077
1262678	Mubarakpur	Mubarakpur	Azamgarh	Azamgarh	Uttar Pradesh	उत्तर प्रदेश	26.0887	83.2909	53263
1262624	Muhammadabad	Muhammadabad	Ferrukhabad	Ferrukhabad	Uttar Pradesh	उत्तर प्रदेश	27.3089	79.4325	22151
1262625	Muhammadabad	Muhammadabad	Mau	Mau	Uttar Pradesh	उत्तर प्रदेश	26.0340	83.3811	24146
1262626	Muhammadabad	Muhammadabad	Ghazipur	Ghazipur	Uttar Pradesh	उत्तर प्रदेश	25.6191	83.7558	33186
10371510	Mundali	Mundali	Meerut	Meerut	Uttar Pradesh	उत्तर प्रदेश	28.8698	77.8266	12287
1262453	Muradnagar	मुरादनगर	Ghaziabad	Ghaziabad	Uttar Pradesh	उत्तर प्रदेश	28.7807	77.4986	89482
1262414	Mursan	Mursan	Hathras	Hathras	Uttar Pradesh	उत्तर प्रदेश	27.5779	77.9409	12310
1262392	Musafir-Khana	Musafir-Khana	Amethi	Amethi	Uttar Pradesh	उत्तर प्रदेश	26.3784	81.7961	8081
1262332	Muzaffarnagar	मुजफ्फरनगरम्	Muzaffarnagar	Muzaffarnagar	Uttar Pradesh	उत्तर प्रदेश	29.4709	77.7033	349706
1262291	Nadigaon	Nadigaon	District Jalaun	District Jalaun	Uttar Pradesh	उत्तर प्रदेश	26.1078	79.0228	7597
1262200	Nagina	Nagina	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.4443	78.4365	76593
1262168	Nagram	Nagram	Lucknow District	Lucknow District	Uttar Pradesh	उत्तर प्रदेश	26.6187	81.1404	9858
1262109	Najibabad	Najibabad	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.6119	78.3427	84006
1262089	Nakur	Nakur	District Saharanpur	District Saharanpur	Uttar Pradesh	उत्तर प्रदेश	29.9196	77.3044	23084
1261998	Nanauta	ननौता	District Saharanpur	District Saharanpur	Uttar Pradesh	उत्तर प्रदेश	29.7122	77.4173	18738
1261968	Nandgaon	नंदगाँव	Mathura	Mathura	Uttar Pradesh	उत्तर प्रदेश	27.7110	77.3865	10449
1261901	Nanpara	Nanpara	Bahraich	Bahraich	Uttar Pradesh	उत्तर प्रदेश	27.8646	81.5004	46280
1261839	Narauli	Narauli	Sambhal	Sambhal	Uttar Pradesh	उत्तर प्रदेश	28.4855	78.7148	17945
1261837	Naraura	Naraura	Bulandshahr	Bulandshahr	Uttar Pradesh	उत्तर प्रदेश	28.2015	78.3872	22432
1261672	Nautanwa	Nautanwa	Maharajganj	Maharajganj	Uttar Pradesh	उत्तर प्रदेश	27.4275	83.4179	32587
1261639	Nawabganj	Nawabganj	Bareilly	Bareilly	Uttar Pradesh	उत्तर प्रदेश	28.5410	79.6346	34134
1261641	Nawabganj	Nawabganj	Bara Banki	Bara Banki	Uttar Pradesh	उत्तर प्रदेश	26.9313	81.1984	79246
1261642	Nawabganj	Nawabganj	Gonda	Gonda	Uttar Pradesh	उत्तर प्रदेश	26.8640	82.1410	17015
1261451	Nichlaul	निचलौल	Maharajganj	Maharajganj	Uttar Pradesh	उत्तर प्रदेश	27.3125	83.7253	17567
1261415	Nihtaur	Nihtaur	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.3242	78.3872	48389
1261262	Niwari	Niwari	Ghaziabad	Ghaziabad	Uttar Pradesh	उत्तर प्रदेश	28.8761	77.5382	10330
1261257	Nizamabad	Nizamabad	Azamgarh	Azamgarh	Uttar Pradesh	उत्तर प्रदेश	26.0529	83.0579	13895
7279746	Noida	नोइडा	Gautam Buddha Nagar	Gautam Buddha Nagar	Uttar Pradesh	उत्तर प्रदेश	28.5800	77.3300	293908
1261122	Nurpur	Nurpur	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.1496	78.4084	39077
1261086	Obra	Obra	Sonbhadra	Sonbhadra	Uttar Pradesh	उत्तर प्रदेश	24.4186	82.9880	56110
1261039	Orai	Orai	District Jalaun	District Jalaun	Uttar Pradesh	उत्तर प्रदेश	25.9902	79.4533	158265
1261037	Oran	Oran	District Banda	District Banda	Uttar Pradesh	उत्तर प्रदेश	25.3688	80.7423	6495
1260954	Pachperwa	Pachperwa	Balrampur	Balrampur	Uttar Pradesh	उत्तर प्रदेश	27.5123	82.6430	15056
1260909	Padrauna	पडरौना	Kushinagar	Kushinagar	Uttar Pradesh	उत्तर प्रदेश	26.9040	83.9809	47181
1260868	Pahasu	Pahasu	Bulandshahr	Bulandshahr	Uttar Pradesh	उत्तर प्रदेश	28.1722	78.0638	18854
1260717	Pali	Pali	Lalitpur	Lalitpur	Uttar Pradesh	उत्तर प्रदेश	24.4919	78.4162	9098
1260713	Palia Kalan	Palia Kalan	Kheri	Kheri	Uttar Pradesh	उत्तर प्रदेश	28.4321	80.5814	38547
1262634	Pandit Deen Dayal Upadhyaya Nagar	Pandit Deen Dayal Upadhyaya Nagar	Chandauli District	Chandauli District	Uttar Pradesh	उत्तर प्रदेश	25.2831	83.1197	109650
1260314	Parichha	Parichha	Jhansi	Jhansi	Uttar Pradesh	उत्तर प्रदेश	25.5079	78.7595	7399
1260313	Parichhatgarh	Parichhatgarh	Meerut	Meerut	Uttar Pradesh	उत्तर प्रदेश	28.9784	77.9342	18990
1260249	Parshadepur	Parshadepur	District Raebareli	District Raebareli	Uttar Pradesh	उत्तर प्रदेश	26.0735	81.4921	10690
1260104	Patiali	Patiali	Kasganj	Kasganj	Uttar Pradesh	उत्तर प्रदेश	27.6909	78.9982	13515
1260046	Patti	Patti	District Pratapgarh	District Pratapgarh	Uttar Pradesh	उत्तर प्रदेश	25.9215	82.2005	9685
1260003	Pawayan	Pawayan	Shajahanpur	Shajahanpur	Uttar Pradesh	उत्तर प्रदेश	28.0663	80.1030	25708
1259818	Phalauda	फलावदा	Meerut	Meerut	Uttar Pradesh	उत्तर प्रदेश	29.1882	77.8300	18545
1259801	Phaphund	Phaphund	Auraiya	Auraiya	Uttar Pradesh	उत्तर प्रदेश	26.5989	79.4644	16675
1259795	Phariha	Phariha	Firozabad	Firozabad	Uttar Pradesh	उत्तर प्रदेश	27.3217	78.4727	6380
1259734	Phulpur	Phulpur	Azamgarh	Azamgarh	Uttar Pradesh	उत्तर प्रदेश	26.0778	82.8761	8893
1259735	Phulpur	Phulpur	Prayagraj	Prayagraj	Uttar Pradesh	उत्तर प्रदेश	25.5490	82.0895	22886
1259701	Pihani	Pihani	Hardoi	Hardoi	Uttar Pradesh	उत्तर प्रदेश	27.6199	80.2034	30369
1259686	Pilibhit	Pilibhit	District Pilibhit	District Pilibhit	Uttar Pradesh	उत्तर प्रदेश	28.6312	79.8044	131008
1259680	Pilkhua	Pilkhua	Hapur	Hapur	Uttar Pradesh	उत्तर प्रदेश	28.7127	77.6560	74212
1259647	Pinahat	Pinahat	Agra	आगरा	Uttar Pradesh	उत्तर प्रदेश	26.8849	78.3765	19511
1259554	Pipraich	पिपराइच	Gorakhpur	Gorakhpur	Uttar Pradesh	उत्तर प्रदेश	26.8274	83.5263	15856
1259337	Pratapgarh	Pratapgarh	District Pratapgarh	District Pratapgarh	Uttar Pradesh	उत्तर प्रदेश	25.8951	81.9424	13672""",
        """1278994	Prayagraj	इलाहाबाद	Prayagraj	Prayagraj	Uttar Pradesh	उत्तर प्रदेश	25.4448	81.8432	1073438
1259283	Pukhrayan	Pukhrayan	Kanpur Dehat	Kanpur Dehat	Uttar Pradesh	उत्तर प्रदेश	26.2237	79.8374	22555
1259190	Puranpur	Puranpur	District Pilibhit	District Pilibhit	Uttar Pradesh	उत्तर प्रदेश	28.5128	80.1483	39988
1259157	Purwa	Purwa	District Unnao	District Unnao	Uttar Pradesh	उत्तर प्रदेश	26.4576	80.7740	22220
1259082	Rabupura	Rabupura	Gautam Buddha Nagar	Gautam Buddha Nagar	Uttar Pradesh	उत्तर प्रदेश	28.2515	77.6025	13949
1259072	Radhakund	Radhakund	Mathura	Mathura	Uttar Pradesh	उत्तर प्रदेश	27.5243	77.4910	6420
1259064	Raebareli	रायबरेली	District Raebareli	District Raebareli	Uttar Pradesh	उत्तर प्रदेश	26.2309	81.2331	186433
1258911	Rajapur	Rajapur	Chitrakoot	Chitrakoot	Uttar Pradesh	उत्तर प्रदेश	25.3890	81.1450	13962
1258652	Ramkola	Ramkola	Kushinagar	Kushinagar	Uttar Pradesh	उत्तर प्रदेश	26.9017	83.8376	13949
1258640	Ramnagar	Ramnagar	Bara Banki	Bara Banki	Uttar Pradesh	उत्तर प्रदेश	27.0850	81.4057	13490
1258642	Ramnagar	Ramnagar	Varanasi	Varanasi	Uttar Pradesh	उत्तर प्रदेश	25.2691	83.0297	44277
1258598	Rampur	Rampur	District Saharanpur	District Saharanpur	Uttar Pradesh	उत्तर प्रदेश	29.8062	77.4525	26257
1258599	Rampur	Rampur	District Rampur	District Rampur	Uttar Pradesh	उत्तर प्रदेश	28.8101	79.0270	296418
1258590	Rampura	Rampura	District Jalaun	District Jalaun	Uttar Pradesh	उत्तर प्रदेश	26.3497	79.1823	11347
1258449	Ranipur	Ranipur	Jhansi	Jhansi	Uttar Pradesh	उत्तर प्रदेश	25.2503	79.0620	18820
1258380	Rasra	Rasra	Ballia	Ballia	Uttar Pradesh	उत्तर प्रदेश	25.8576	83.8549	31876
1258375	Rasulabad	Rasulabad	District Unnao	District Unnao	Uttar Pradesh	उत्तर प्रदेश	26.7449	80.4901	7800
1258352	Rath	Rath	District Hamirpur	District Hamirpur	Uttar Pradesh	उत्तर प्रदेश	25.5947	79.5666	61728
1258292	Raya	Raya	Mathura	Mathura	Uttar Pradesh	उत्तर प्रदेश	27.5561	77.7897	20008
1258207	Renukut	Renukut	Sonbhadra	Sonbhadra	Uttar Pradesh	उत्तर प्रदेश	24.2164	83.0358	62413
1258203	Reoti	रेवती	Ballia	Ballia	Uttar Pradesh	उत्तर प्रदेश	25.8509	84.3778	23819
1258164	Richha	रिछा	Bareilly	Bareilly	Uttar Pradesh	उत्तर प्रदेश	28.6947	79.5228	19459
1258111	Robertsganj	राबर्ट्स्गञ्ज	Sonbhadra	Sonbhadra	Uttar Pradesh	उत्तर प्रदेश	24.6886	83.0678	37855
1258012	Rudarpur	Rudarpur	Deoria	Deoria	Uttar Pradesh	उत्तर प्रदेश	26.4447	83.6130	30873
1257940	Rura	Rura	Kanpur Dehat	Kanpur Dehat	Uttar Pradesh	उत्तर प्रदेश	26.4900	79.9011	15908
1257896	Sadabad	Sadabad	Hathras	Hathras	Uttar Pradesh	उत्तर प्रदेश	27.4382	78.0376	36093
1257887	Sadat	Sadat	Ghazipur	Ghazipur	Uttar Pradesh	उत्तर प्रदेश	25.6712	83.3027	11211
1257854	Safipur	Safipur	District Unnao	District Unnao	Uttar Pradesh	उत्तर प्रदेश	26.7378	80.3435	24801
1257806	Saharanpur	Saharanpur	District Saharanpur	District Saharanpur	Uttar Pradesh	उत्तर प्रदेश	29.9679	77.5452	484873
1257802	Sahaspur	सहासपुर	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.1212	78.6227	24452
1257800	Sahaswan	Sahaswan	Budaun	Budaun	Uttar Pradesh	उत्तर प्रदेश	28.0723	78.7508	60953
1257799	Sahawar	Sahawar	Kasganj	Kasganj	Uttar Pradesh	उत्तर प्रदेश	27.7960	78.8337	22201
1257775	Saidpur	Saidpur	Bulandshahr	Bulandshahr	Uttar Pradesh	उत्तर प्रदेश	28.6109	77.9090	14496
1257776	Saidpur	Saidpur	Ghazipur	Ghazipur	Uttar Pradesh	उत्तर प्रदेश	25.5375	83.2238	22904
1257703	Sakit	Sakit	Etah District	Etah District	Uttar Pradesh	उत्तर प्रदेश	27.4346	78.7790	7811
1257599	Salon	सलोन	District Raebareli	District Raebareli	Uttar Pradesh	उत्तर प्रदेश	26.0286	81.4540	14312
1257540	Sambhal	संभल	Sambhal	Sambhal	Uttar Pradesh	उत्तर प्रदेश	28.5850	78.5696	196109
1257498	Samthar	Samthar	Jhansi	Jhansi	Uttar Pradesh	उत्तर प्रदेश	25.8435	78.9068	21582
1257461	Sandi	Sandi	Hardoi	Hardoi	Uttar Pradesh	उत्तर प्रदेश	27.2887	79.9519	25008
1257459	Sandila	Sandila	Hardoi	Hardoi	Uttar Pradesh	उत्तर प्रदेश	27.0699	80.5150	53182
1257268	Sarai Akil	Sarai Akil	Kaushambi District	Kaushambi District	Uttar Pradesh	उत्तर प्रदेश	25.3789	81.5104	17443
1257264	Sarai Ekdil	Sarai Ekdil	District Etawah	District Etawah	Uttar Pradesh	उत्तर प्रदेश	26.7444	79.0935	10594
1257260	Sarai Mir	Sarai Mir	Azamgarh	Azamgarh	Uttar Pradesh	उत्तर प्रदेश	26.0270	82.9184	17849
1257219	Sarauli	Sarauli	Bareilly	Bareilly	Uttar Pradesh	उत्तर प्रदेश	28.4940	79.0918	20923
10711730	Saraura Kalan	Saraura Kalan	Sitapur	Sitapur	Uttar Pradesh	उत्तर प्रदेश	27.4191	80.8412	5194
1257196	Sardhana	सरधना	Meerut	Meerut	Uttar Pradesh	उत्तर प्रदेश	29.1455	77.6143	49857
1257167	Sarila	Sarila	District Hamirpur	District Hamirpur	Uttar Pradesh	उत्तर प्रदेश	25.7758	79.6753	8012
1257077	Sasni	Sasni	Hathras	Hathras	Uttar Pradesh	उत्तर प्रदेश	27.7029	78.0828	13498
1257005	Satrikh	Satrikh	Bara Banki	Bara Banki	Uttar Pradesh	उत्तर प्रदेश	26.8605	81.1957	11023
1256976	Saurikh	सौरिख	Kannauj	Kannauj	Uttar Pradesh	उत्तर प्रदेश	27.0305	79.4881	12055
1256832	Seohara	Seohara	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.2090	78.5884	46546
1256753	Shahabad	Shahabad	District Rampur	District Rampur	Uttar Pradesh	उत्तर प्रदेश	28.5668	79.0096	34962
1256755	Shahabad	Shahabad	Hardoi	Hardoi	Uttar Pradesh	उत्तर प्रदेश	27.6431	79.9402	73606
1256735	Shahganj	Shahganj	Jaunpur	Jaunpur	Uttar Pradesh	उत्तर प्रदेश	26.0496	82.6842	26510
1256731	Shahi	Shahi	Bareilly	Bareilly	Uttar Pradesh	उत्तर प्रदेश	28.5502	79.3176	16064
1256728	Shahjanpur	Shahjanpur	Shajahanpur	Shajahanpur	Uttar Pradesh	उत्तर प्रदेश	27.8817	79.9092	320434
1256713	Shahpur	Shahpur	Muzaffarnagar	Muzaffarnagar	Uttar Pradesh	उत्तर प्रदेश	29.3501	77.5516	18874
1256671	Shamli	Shamli	Shamli	Shamli	Uttar Pradesh	उत्तर प्रदेश	29.4497	77.3096	97966
1256659	Shamsabad	Shamsabad	Ferrukhabad	Ferrukhabad	Uttar Pradesh	उत्तर प्रदेश	27.5371	79.4380	25266
1256660	Shamsabad	Shamsabad	Agra	आगरा	Uttar Pradesh	उत्तर प्रदेश	27.0172	78.1236	31009
1256650	Shankargarh	शंकरगढ़	Prayagraj	Prayagraj	Uttar Pradesh	उत्तर प्रदेश	25.1820	81.6177	14137
1256574	Shergarh	Shergarh	Bareilly	Bareilly	Uttar Pradesh	उत्तर प्रदेश	28.6513	79.3681	14076
1256569	Sherkot	Sherkot	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.3270	78.5743	57361
1256532	Shikarpur	Shikarpur	Bulandshahr	Bulandshahr	Uttar Pradesh	उत्तर प्रदेश	28.2807	78.0141	34649
1256529	Shikohabad	Shikohabad	Firozabad	Firozabad	Uttar Pradesh	उत्तर प्रदेश	27.1080	78.5866	99678
1256468	Shishgarh	Shishgarh	Bareilly	Bareilly	Uttar Pradesh	उत्तर प्रदेश	28.7293	79.3147	23471
1256372	Sidhauli	Sidhauli	Sitapur	Sitapur	Uttar Pradesh	उत्तर प्रदेश	27.2820	80.8345	22193
1256367	Sidhpura	Sidhpura	Kasganj	Kasganj	Uttar Pradesh	उत्तर प्रदेश	27.6331	78.8692	14815
1256329	Sikandarabad	Sikandarabad	Bulandshahr	Bulandshahr	Uttar Pradesh	उत्तर प्रदेश	28.4523	77.7000	73379
1256328	Sikandarpur	Sikandarpur	Ballia	Ballia	Uttar Pradesh	उत्तर प्रदेश	26.0433	84.0530	24177
1256324	Sikandra	Sikandra	Kanpur Dehat	Kanpur Dehat	Uttar Pradesh	उत्तर प्रदेश	26.3672	79.6298	12289
1256322	Sikandra Rao	Sikandra Rao	Hathras	Hathras	Uttar Pradesh	उत्तर प्रदेश	27.6886	78.3799	42229
10269873	Sikhera	Sikhera	Ghaziabad	Ghaziabad	Uttar Pradesh	उत्तर प्रदेश	28.8617	77.5708	5024
1256096	Sirathu	Sirathu	Kaushambi District	Kaushambi District	Uttar Pradesh	उत्तर प्रदेश	25.6429	81.3186	13598
1256053	Sirsa	Sirsa	Prayagraj	Prayagraj	Uttar Pradesh	उत्तर प्रदेश	25.2634	82.0919	12608
1256050	Sirsaganj	Sirsaganj	Firozabad	Firozabad	Uttar Pradesh	उत्तर प्रदेश	27.0572	78.6866	29034
1256040	Sirsi	Sirsi	Sambhal	Sambhal	Uttar Pradesh	उत्तर प्रदेश	28.6392	78.6430	22549
1256003	Sisauli	सिसौली	Muzaffarnagar	Muzaffarnagar	Uttar Pradesh	उत्तर प्रदेश	29.4139	77.4689	15837
1255995	Siswa Bazar	Siswa Bazar	Maharajganj	Maharajganj	Uttar Pradesh	उत्तर प्रदेश	27.1465	83.7580	19939
1255969	Sitapur	Sitapur	Sitapur	Sitapur	Uttar Pradesh	उत्तर प्रदेश	27.5619	80.6826	164435
1255704	Soron	Soron	Kasganj	Kasganj	Uttar Pradesh	उत्तर प्रदेश	27.8906	78.7462	28683
1255597	Suar	Suar	District Rampur	District Rampur	Uttar Pradesh	उत्तर प्रदेश	29.0284	79.0565	28941
1255491	Sultanpur	Sultanpur	District Sultanpur	District Sultanpur	Uttar Pradesh	उत्तर प्रदेश	26.2579	82.0727	110368
1255346	Surianwan	Surianwan	Bhadohi	Bhadohi	Uttar Pradesh	उत्तर प्रदेश	25.4639	82.4192	19157
1255224	Tajpur	Tajpur	Bijnor	Bijnor	Uttar Pradesh	उत्तर प्रदेश	29.1624	78.4846	17529
1255146	Talbahat	Talbahat	Lalitpur	Lalitpur	Uttar Pradesh	उत्तर प्रदेश	25.0436	78.4344	13789
1255127	Talgram	Talgram	Kannauj	Kannauj	Uttar Pradesh	उत्तर प्रदेश	27.0475	79.6481	10629
1255023	Tanda	Tanda	District Rampur	District Rampur	Uttar Pradesh	उत्तर प्रदेश	28.9762	78.9419	44822
1255024	Tanda	Tanda	Ambedkar Nagar	Ambedkar Nagar	Uttar Pradesh	उत्तर प्रदेश	26.5495	82.6584	88073
1254695	Thakurdwara	Thakurdwara	Moradabad	Moradabad	Uttar Pradesh	उत्तर प्रदेश	29.1920	78.8615	39860
1254673	Thana Bhawan	Thana Bhawan	Shamli	Shamli	Uttar Pradesh	उत्तर प्रदेश	29.5861	77.4181	33498
1254536	Tikaitnagar	Tikaitnagar	Bara Banki	Bara Banki	Uttar Pradesh	उत्तर प्रदेश	26.9461	81.5658	8806
1254513	Tikri	Tikri	Baghpat	Baghpat	Uttar Pradesh	उत्तर प्रदेश	29.2291	77.3548	13646
1254481	Tilhar	Tilhar	Shajahanpur	Shajahanpur	Uttar Pradesh	उत्तर प्रदेश	27.9628	79.7383	57043
1254442	Tindwari	Tindwari	District Banda	District Banda	Uttar Pradesh	उत्तर प्रदेश	25.6174	80.5272	10406
1254302	Titron	तीतरों	District Saharanpur	District Saharanpur	Uttar Pradesh	उत्तर प्रदेश	29.6682	77.3239	11569
1254222	Tori-Fatehpur	Tori-Fatehpur	Jhansi	Jhansi	Uttar Pradesh	उत्तर प्रदेश	25.4550	79.1143	10210
1254102	Tulsipur	Tulsipur	Balrampur	Balrampur	Uttar Pradesh	उत्तर प्रदेश	27.5337	82.4165	22486
1254069	Tundla	Tundla	Firozabad	Firozabad	Uttar Pradesh	उत्तर प्रदेश	27.2146	78.2368	50939
1253930	Ugu	Ugu	District Unnao	District Unnao	Uttar Pradesh	उत्तर प्रदेश	26.7968	80.3209	6518
1253918	Ujhani	Ujhani	Budaun	Budaun	Uttar Pradesh	उत्तर प्रदेश	28.0031	79.0082	56309
1253785	Un	Un	Shamli	Shamli	Uttar Pradesh	उत्तर प्रदेश	29.5848	77.2554	15007
1253747	Unnao	Unnao	District Unnao	District Unnao	Uttar Pradesh	उत्तर प्रदेश	26.5471	80.4878	161671
1253673	Usehat	Usehat	Budaun	Budaun	Uttar Pradesh	उत्तर प्रदेश	27.7980	79.2376	15068
1253638	Utraula	उतरैला	Balrampur	Balrampur	Uttar Pradesh	उत्तर प्रदेश	27.3193	82.4187	28437
1253405	Varanasi	काशी	Varanasi	Varanasi	Uttar Pradesh	उत्तर प्रदेश	25.3167	83.0104	1164404
1253079	Vrindavan	Vrindavan	Mathura	Mathura	Uttar Pradesh	उत्तर प्रदेश	27.5811	77.6966	60195
1252892	Wazirganj	Wazirganj	Budaun	Budaun	Uttar Pradesh	उत्तर प्रदेश	28.2114	79.0567	19372
1252702	Zafarabad	Zafarabad	Jaunpur	Jaunpur	Uttar Pradesh	उत्तर प्रदेश	25.6987	82.7335	9106
1252698	Zaidpur	ज़ैदपुर	Bara Banki	Bara Banki	Uttar Pradesh	उत्तर प्रदेश	26.8309	81.3293	33397
1252692	Zamania	Zamania	Ghazipur	Ghazipur	Uttar Pradesh	उत्तर प्रदेश	25.4196	83.5579	32008
1278974	Almora	अलमोडा	Almora	Almora	Uttarakhand	उत्तराखंड	29.5971	79.6591	32442
1277907	Bageshwar	Bageshwar	Bageshwar	Bageshwar	Uttarakhand	उत्तराखंड	29.8374	79.7716	8708
1276917	Barkot	Barkot	Uttarkashi	Uttarkashi	Uttarakhand	उत्तराखंड	30.8086	78.2060	7725
1276642	Bazpur	Bazpur	Udham Singh Nagar	Udham Singh Nagar	Uttarakhand	उत्तराखंड	29.1530	79.1081	23900
1275931	Bhim Tal	Bhim Tal	Nainital	Nainital	Uttarakhand	उत्तराखंड	29.3445	79.5634	6625
1275826	Bhowali	Bhowali	Nainital	Nainital	Uttarakhand	उत्तराखंड	29.3898	79.5048	5685
1275526	Birbhaddar	Birbhaddar	Dehradun	Dehradun	Uttarakhand	उत्तराखंड	30.0712	78.2819	13058
1273880	Clement Town	क्लेमेंट टाऊन	Dehradun	Dehradun	Uttarakhand	उत्तराखंड	30.2636	78.0086	20806
1273313	Dehradun	देहरादुन	Dehradun	Dehradun	Uttarakhand	उत्तराखंड	30.3244	78.0339	522081
1272864	Dharchula	Dharchula	Pithoragarh	Pithoragarh	Uttarakhand	उत्तराखंड	29.8471	80.5195	7331
1272444	Doiwala	Doiwala	Dehradun	Dehradun	Uttarakhand	उत्तराखंड	30.1767	78.1166	8247
1270498	Haldwani	हल्द्वानी	Nainital	Nainital	Uttarakhand	उत्तराखंड	29.2225	79.5286	139497
1270127	Harbatpur	Harbatpur	Dehradun	Dehradun	Uttarakhand	उत्तराखंड	30.4386	77.7406	9478
1270351	Haridwar	हरिद्वार	Haridwar	Haridwar	Uttarakhand	उत्तराखंड	29.9479	78.1603	186079
1269168	Jaspur	जसपुर	Udham Singh Nagar	Udham Singh Nagar	Uttarakhand	उत्तराखंड	29.2792	78.8280	42524
1268814	Joshimath	Joshimath	Chamoli	Chamoli	Uttarakhand	उत्तराखंड	30.5554	79.5644	13865
1268513	Kaladhungi	Kaladhungi	Nainital	Nainital	Uttarakhand	उत्तराखंड	29.2835	79.3510	6763
1268510	Kalagarh Project Colony	Kalagarh Project Colony	Garhwal	Garhwal	Uttarakhand	उत्तराखंड	29.4778	78.7845	13298
1267579	Kashipur	काशीपुर	Udham Singh Nagar	Udham Singh Nagar	Uttarakhand	उत्तराखंड	29.2140	78.9569	103138
1266843	Khatima	Khatima	Udham Singh Nagar	Udham Singh Nagar	Uttarakhand	उत्तराखंड	28.9213	79.9707	15714
1266575	Kichha	Kichha	Udham Singh Nagar	Udham Singh Nagar	Uttarakhand	उत्तराखंड	28.9115	79.5201	34904
1266014	Kotdwara	Kotdwara	Garhwal	Garhwal	Uttarakhand	उत्तराखंड	29.7461	78.5222	27009
1265208	Laksar	Laksar	Haridwar	Haridwar	Uttarakhand	उत्तराखंड	29.7587	78.0415	19270
1265074	Lansdowne	Lansdowne	Garhwal	Garhwal	Uttarakhand	उत्तराखंड	29.8418	78.6801	8198
1264850	Lohaghat	Lohaghat	Champawat	Champawat	Uttarakhand	उत्तराखंड	29.4036	80.0897	6758
1263761	Manglaur	Manglaur	Haridwar	Haridwar	Uttarakhand	उत्तराखंड	29.7909	77.8784	46395
1262374	Mussoorie	मसुरी	Dehradun	Dehradun	Uttarakhand	उत्तराखंड	30.4550	78.0707	25753
1262117	Naini Tal	Naini Tal	Nainital	Nainital	Uttarakhand	उत्तराखंड	29.3974	79.4469	42309
1260016	Pauri	पौड़ी	Garhwal	Garhwal	Uttarakhand	उत्तराखंड	30.1529	78.7771	26514
1259503	Pithoragarh	Pithoragarh	Pithoragarh	Pithoragarh	Uttarakhand	उत्तराखंड	29.5835	80.2095	47571
1258967	Raipur	Raipur	Dehradun	Dehradun	Uttarakhand	उत्तराखंड	30.3110	78.0898	27702
1258942	Raiwala Bara	Raiwala Bara	Dehradun	Dehradun	Uttarakhand	उत्तराखंड	30.0186	78.2293	5198
1258637	Ramnagar	Ramnagar	Nainital	Nainital	Uttarakhand	उत्तराखंड	29.3925	79.1283	51244
1258455	Ranikhet	Ranikhet	Almora	Almora	Uttarakhand	उत्तराखंड	29.6408	79.4323	19873
1258128	Rishikesh	Rishikesh	Dehradun	Dehradun	Uttarakhand	उत्तराखंड	30.1078	78.2926	66390
1258044	Roorkee	रुडकी	Haridwar	Haridwar	Uttarakhand	उत्तराखंड	29.8663	77.8912	103894
8740322	Rudrapur	रुद्रपुर	Udham Singh Nagar	Udham Singh Nagar	Uttarakhand	उत्तराखंड	28.9800	79.4000	154554
1255963	Sitarganj	Sitarganj	Udham Singh Nagar	Udham Singh Nagar	Uttarakhand	उत्तराखंड	28.9293	79.7044	24225
1255635	Srinagar	Srinagar	Garhwal	Garhwal	Uttarakhand	उत्तराखंड	30.2224	78.7834	20216""",
        """1255489	Sultanpur	Sultanpur	Haridwar	Haridwar	Uttarakhand	उत्तराखंड	29.7553	78.1103	8518
1255027	Tanakpur	Tanakpur	Champawat	Champawat	Uttarakhand	उत्तराखंड	29.0740	80.1114	16905
1254808	Tehri	टिहरी	Tehri Garhwal	Tehri Garhwal	Uttarakhand	उत्तराखंड	30.3909	78.4803	27611
1253628	Uttarkashi	Uttarkashi	Uttarkashi	Uttarkashi	Uttarakhand	उत्तराखंड	30.7299	78.4434	17123
1273943	Vikasnagar	Vikasnagar	Dehradun	Dehradun	Uttarakhand	उत्तराखंड	30.4694	77.7728	13055
1279334	Adra	Adra	Puruliya	Puruliya	West Bengal	West Bengal	23.4967	86.6836	22159
1279225	Ahmadpur	Ahmadpur	Birbhum	Birbhum	West Bengal	West Bengal	23.8301	87.6866	8855
7302860	Aistala	Aistala	Nadia	Nadia	West Bengal	West Bengal	23.1800	88.5800	19425
1279003	Alipur Duar	Alipur Duar	Alipurduar	Alipurduar	West Bengal	West Bengal	26.4835	89.5229	65232
1278774	Amlagora	Amlagora	Paschim Medinipur	Paschim Medinipur	West Bengal	West Bengal	22.8462	87.3356	19038
1278703	Amta	Amta	Haora	Haora	West Bengal	West Bengal	22.5834	88.0104	16753
13715585	Anantabati	Anantabati	Haora	Haora	West Bengal	West Bengal	22.6369	88.1458	9171
1278466	Arambagh	Arambagh	Hugli	Hugli	West Bengal	West Bengal	22.8833	87.7833	60639
1278314	Asansol	आसनसोल	Paschim Bardhaman	Paschim Bardhaman	West Bengal	West Bengal	23.6833	86.9833	504271
7302861	Ashoknagar Kalyangarh	Ashoknagar Kalyangarh	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.8642	88.6370	111475
1277950	Baduria	Baduria	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.7443	88.7866	49547
1277897	Bagdogra	बागडोगरा	Darjeeling	Darjeeling	West Bengal	West Bengal	26.6993	88.3118	17372
1348615	Bagnan	Bagnan	Hugli	Hugli	West Bengal	West Bengal	22.9334	88.1386	8494
1277844	Bagula	Bagula	Nadia	Nadia	West Bengal	West Bengal	23.3366	88.6411	20999
1277820	Baharampur	बहरमपुर	Murshidabad	Murshidabad	West Bengal	West Bengal	24.1047	88.2515	180547
7302862	Bahula	Bahula	Paschim Bardhaman	Paschim Bardhaman	West Bengal	West Bengal	23.6518	87.1647	16264
1277780	Baidyabati	Baidyabati	Hugli	Hugli	West Bengal	West Bengal	22.7850	88.3259	115504
1277634	Balarampur	Balarampur	Puruliya	Puruliya	West Bengal	West Bengal	23.0971	86.2229	22847
1277539	Bali	Bali	Haora	Haora	West Bengal	West Bengal	22.6486	88.3411	296973
1277581	Bali Chak	Bali Chak	Paschim Medinipur	Paschim Medinipur	West Bengal	West Bengal	22.3648	87.5530	12957
1277508	Balurghat	Balurghat	Dakshin Dinajpur	Dakshin Dinajpur	West Bengal	West Bengal	25.2210	88.7773	153279
13715567	Bamunpara	Bamunpara	Haora	Haora	West Bengal	West Bengal	22.6635	88.0804	5346
1277324	Bangaon	बानगावं	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	23.0455	88.8308	111693
1348747	Bankra	Bankra	Haora	Haora	West Bengal	West Bengal	22.6029	88.2775	56273
1348726	Bankul	Bankul	Haora	Haora	West Bengal	West Bengal	22.6688	88.1160	6779
1277264	Bankura	Bankura	Bankura	Bankura	West Bengal	West Bengal	23.2324	87.0716	133966
1277240	Bansbaria	Bansbaria	Hugli	Hugli	West Bengal	West Bengal	22.9539	88.4010	108474
1277100	Barakpur	Barakpur	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.7660	88.3634	148174
1277065	Barasat	Barasat	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.7215	88.4820	298127
1277029	Barddhaman	Barddhaman	Purba Bardhaman	Purba Bardhaman	West Bengal	West Bengal	23.2557	87.8569	301725
1276932	Barjora	Barjora	Bankura	Bankura	West Bengal	West Bengal	23.4275	87.2904	12294
1276832	Baruipur	Baruipur	South 24 Parganas	South 24 Parganas	West Bengal	West Bengal	22.3654	88.4325	53128
1276759	Basirhat City	Basirhat City	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.6614	88.8548	143007
1348694	Begampur	Begampur	Hugli	Hugli	West Bengal	West Bengal	22.7307	88.2576	9831
1276548	Beldanga	Beldanga	Murshidabad	Murshidabad	West Bengal	West Bengal	23.9343	88.2602	27489
1276520	Beliator	Beliator	Bankura	Bankura	West Bengal	West Bengal	23.3205	87.2208	6014
1276320	Bhadreswar	Bhadreswar	Hugli	Hugli	West Bengal	West Bengal	22.8245	88.3384	121662
1348737	Bhandardaha	Bhandardaha	Haora	Haora	West Bengal	West Bengal	22.6148	88.1919	5079
1276058	Bhatpara	Bhatpara	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.8664	88.4011	483129
7284803	Birpara	Birpara	Alipurduar	Alipurduar	West Bengal	West Bengal	26.7042	89.1455	30000
1275462	Bishnupur	Bishnupur	Bankura	Bankura	West Bengal	West Bengal	23.0738	87.3199	64041
1275346	Bolpur	बोलपुर	Birbhum	Birbhum	West Bengal	West Bengal	23.6628	87.6970	70998
1277723	Budge Budge	Budge Budge	South 24 Parganas	South 24 Parganas	West Bengal	West Bengal	22.4827	88.1818	76837
1274984	Canning	Canning	South 24 Parganas	South 24 Parganas	West Bengal	West Bengal	22.3140	88.6651	42132
1348753	Chakapara	Chakapara	Haora	Haora	West Bengal	West Bengal	22.6322	88.3486	27320
1274784	Chandannagar	चंदनगर	Hugli	Hugli	West Bengal	West Bengal	22.8622	88.3680	180623
1274699	Chandrakona	Chandrakona	Paschim Medinipur	Paschim Medinipur	West Bengal	West Bengal	22.7333	87.5167	21855
1274043	Chittaranjan	Chittaranjan	Paschim Bardhaman	Paschim Bardhaman	West Bengal	West Bengal	23.8568	86.9032	45305
1344069	Contai	Contai	Purba Medinipur	Purba Medinipur	West Bengal	West Bengal	21.7798	87.7489	88702
13731844	Cooper's Camp	Cooper's Camp	Nadia	Nadia	West Bengal	West Bengal	23.1661	88.5895	23119
1273642	Dalkola	Dalkola	Uttar Dinajpur	Uttar Dinajpur	West Bengal	West Bengal	25.8758	87.8401	15285
1272243	Dam Dam	Dam Dam	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.6334	88.4229	122719
1273467	Darjiling	Darjiling	Darjeeling	Darjeeling	West Bengal	West Bengal	27.0333	88.2667	123797
1273379	Daulatpur	Daulatpur	Dakshin Dinajpur	Dakshin Dinajpur	West Bengal	West Bengal	25.3260	88.3299	7620
1273347	Debipur	Debipur	Murshidabad	Murshidabad	West Bengal	West Bengal	24.2503	88.6182	9613
1348780	Dhulagari	Dhulagari	Haora	Haora	West Bengal	West Bengal	22.5821	88.1710	21080
1272689	Dhulian	Dhulian	Murshidabad	Murshidabad	West Bengal	West Bengal	24.6813	87.9535	77070
1272674	Dhupgari	Dhupgari	Jalpaiguri	Jalpaiguri	West Bengal	West Bengal	26.5890	89.0073	41168
1272657	Diamond Harbour	Diamond Harbour	South 24 Parganas	South 24 Parganas	West Bengal	West Bengal	22.1927	88.1895	41802
1272532	Dinhata	Dinhata	Cooch Behar District	Cooch Behar District	West Bengal	West Bengal	26.1353	89.4613	42381
1272320	Dubrajpur	Dubrajpur	Birbhum	Birbhum	West Bengal	West Bengal	23.7902	87.3765	35087
1348739	Dumjor	Dumjor	Haora	Haora	West Bengal	West Bengal	22.6199	88.2457	17972
1272175	Durgapur	दुर्गापुर	Paschim Bardhaman	Paschim Bardhaman	West Bengal	West Bengal	23.5158	87.3080	518872
1272101	Egra	Egra	Purba Medinipur	Purba Medinipur	West Bengal	West Bengal	21.8995	87.5379	32832
1271965	Falakata	Falakata	Alipurduar	Alipurduar	West Bengal	West Bengal	26.5196	89.2042	20119
1271954	Farakka	फ़रक्का	Murshidabad	Murshidabad	West Bengal	West Bengal	24.8167	87.9000	21834
1271871	Fort Gloster	Fort Gloster	Haora	Haora	West Bengal	West Bengal	22.5044	88.1833	18350
8985894	Gangadharpur	Gangadharpur	Hugli	Hugli	West Bengal	West Bengal	22.7600	88.2200	7862
1271670	Gangarampur	Gangarampur	Dakshin Dinajpur	Dakshin Dinajpur	West Bengal	West Bengal	25.4014	88.5298	65316
1271346	Ghatal	Ghatal	Paschim Medinipur	Paschim Medinipur	West Bengal	West Bengal	22.6624	87.7340	54658
1271142	Gobardanga	Gobardanga	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.8774	88.7548	43808
1348791	Gobindapur	Gobindapur	Haora	Haora	West Bengal	West Bengal	22.5931	88.0914	11665
1349263	Gopalpur	Gopalpur	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.6184	88.7512	6890
1270845	Goyerkata	Goyerkata	Jalpaiguri	Jalpaiguri	West Bengal	West Bengal	26.6998	89.0256	66358
1270598	Guskhara	Guskhara	Purba Bardhaman	Purba Bardhaman	West Bengal	West Bengal	23.4928	87.7348	33780
1270568	Habra	Habra	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.8420	88.6561	139297
1344377	Haldia	Haldia	Purba Medinipur	Purba Medinipur	West Bengal	West Bengal	22.0605	88.1098	170695
1270504	Haldibari	Haldibari	Cooch Behar District	Cooch Behar District	West Bengal	West Bengal	26.3389	88.7822	14099
1270484	Halisahar	Halisahar	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.9322	88.4186	128172
1270336	Haringhata	Haringhata	Nadia	Nadia	West Bengal	West Bengal	22.9647	88.5745	9705
1348581	Haripur	Haripur	Hugli	Hugli	West Bengal	West Bengal	22.9361	88.2319	7327
1270245	Hasimara	Hasimara	Alipurduar	Alipurduar	West Bengal	West Bengal	26.7469	89.3538	40000
1270396	Howrah	Howrah	Haora	Haora	West Bengal	West Bengal	22.5769	88.3186	1027672
1269910	Hugli	Hugli	Hugli	Hugli	West Bengal	West Bengal	22.9088	88.3967	177005
1269665	Islampur	Islampur	Uttar Dinajpur	Uttar Dinajpur	West Bengal	West Bengal	26.2654	88.1898	55691
1348792	Islampur	Islampur	Haora	Haora	West Bengal	West Bengal	22.5742	88.0581	7813
1269587	Jagatballabhpur	Jagatballabhpur	Haora	Haora	West Bengal	West Bengal	22.6800	88.1111	7113
7284820	Jaigaon	Jaigaon	Alipurduar	Alipurduar	West Bengal	West Bengal	26.8477	89.3756	158664
1269388	Jalpaiguri	Jalpaiguri	Jalpaiguri	Jalpaiguri	West Bengal	West Bengal	26.5167	88.7333	107832
1269280	Jamuria	Jamuria	Paschim Bardhaman	Paschim Bardhaman	West Bengal	West Bengal	23.7047	87.0787	160242
1269247	Jangipur	Jangipur	Murshidabad	Murshidabad	West Bengal	West Bengal	24.4700	88.0766	82548
1269094	Jaynagar Majilpur	Jaynagar Majilpur	South 24 Parganas	South 24 Parganas	West Bengal	West Bengal	22.1752	88.4201	25922
1269026	Jhalida	Jhalida	Puruliya	Puruliya	West Bengal	West Bengal	23.3654	85.9764	18057
1268990	Jhargram	Jhargram	Jhargram	Jhargram	West Bengal	West Bengal	22.4538	86.9950	57796
11189030	Joka	जोका	South 24 Parganas	South 24 Parganas	West Bengal	West Bengal	22.4531	88.3023	9302
1268566	Kakdwip	Kakdwip	South 24 Parganas	South 24 Parganas	West Bengal	West Bengal	21.8791	88.1913	19368
1268403	Kalimpong	Kalimpong	Kalimpong	Kalimpong	West Bengal	West Bengal	27.0346	88.6308	43000
1268383	Kaliyaganj	Kaliyaganj	Uttar Dinajpur	Uttar Dinajpur	West Bengal	West Bengal	25.6344	88.3267	51748
1268341	Kalna	Kalna	Purba Bardhaman	Purba Bardhaman	West Bengal	West Bengal	23.2194	88.3629	53964
1268293	Kalyani	Kalyani	Nadia	Nadia	West Bengal	West Bengal	22.9757	88.4337	93184
1268257	Kamarhati	Kamarhati	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.6711	88.3747	332965
1268715	Kanchrapara	Kanchrapara	Nadia	Nadia	West Bengal	West Bengal	22.9600	88.4285	136954
1268135	Kandi	Kandi	Murshidabad	Murshidabad	West Bengal	West Bengal	23.9595	88.0402	54848
13733159	Karbala Tea Garden	Karbala Tea Garden	Jalpaiguri	Jalpaiguri	West Bengal	West Bengal	26.7938	89.0705	7958
1267754	Karimpur	Karimpur	Nadia	Nadia	West Bengal	West Bengal	23.9759	88.6192	9565
1267457	Katoya	Katoya	Purba Bardhaman	Purba Bardhaman	West Bengal	West Bengal	23.6456	88.1326	78408
1267290	Kenda	Kenda	Puruliya	Puruliya	West Bengal	West Bengal	23.1959	86.5150	15131
1348583	Kesabpur	Kesabpur	Hugli	Hugli	West Bengal	West Bengal	22.9683	88.2628	10921
1266976	Kharagpur	खरगपुर	Paschim Medinipur	Paschim Medinipur	West Bengal	West Bengal	22.3397	87.3250	219665
1266962	Kharar	Kharar	Paschim Medinipur	Paschim Medinipur	West Bengal	West Bengal	22.7221	87.6782	12049
1266945	Khardah	Khardah	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.7186	88.3781	128346
1266838	Khatra	Khatra	Bankura	Bankura	West Bengal	West Bengal	22.9762	86.8546	16484
1266436	Koch Bihar	Koch Bihar	Cooch Behar District	Cooch Behar District	West Bengal	West Bengal	26.3254	89.4451	78737
1275004	Kolkata	कलकत्ता	Kolkata	Kolkata	West Bengal	West Bengal	22.5626	88.3630	4631392
1266179	Konnagar	Konnagar	Hugli	Hugli	West Bengal	West Bengal	22.7051	88.3445	76082
1265859	Krishnanagar	कृष्णनगर	Nadia	Nadia	West Bengal	West Bengal	23.4058	88.4907	145926
1348742	Krishnapur	Krishnapur	Hugli	Hugli	West Bengal	West Bengal	22.6703	88.2694	7325
1265711	Kulti	Kulti	Paschim Bardhaman	Paschim Bardhaman	West Bengal	West Bengal	23.7317	86.8437	305405
1267675	Kurseong	Kurseong	Darjeeling	Darjeeling	West Bengal	West Bengal	26.8825	88.2773	46427
1265220	Lakhyabad	लोयाबाद	Puruliya	Puruliya	West Bengal	West Bengal	23.6667	86.6667	33162
1265166	Lalgola	Lalgola	Murshidabad	Murshidabad	West Bengal	West Bengal	24.4224	88.2524	28442
1264614	Madanpur	Madanpur	Nadia	Nadia	West Bengal	West Bengal	23.0059	88.4917	12959
1264543	Madhyamgram	मध्यमग्राम	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.6894	88.4459	161126
1348843	Maheshtala	Maheshtala	South 24 Parganas	South 24 Parganas	West Bengal	West Bengal	22.5086	88.2532	448317
1348775	Mahiari	Mahiari	Haora	Haora	West Bengal	West Bengal	22.5883	88.2354	17051
1264368	Mahishadal	Mahishadal	Purba Medinipur	Purba Medinipur	West Bengal	West Bengal	22.1862	87.9807	17988
1264301	Mainaguri	Mainaguri	Jalpaiguri	Jalpaiguri	West Bengal	West Bengal	26.5626	88.8204	29459
1269723	Malda	इंग्लिश बाजार	Malda District	Malda District	West Bengal	West Bengal	25.0045	88.1457	170039
1348776	Masila	Masila	Haora	Haora	West Bengal	West Bengal	22.5808	88.2328	11461
1263395	Matabhanga	Matabhanga	Cooch Behar District	Cooch Behar District	West Bengal	West Bengal	26.3420	89.2155	22642
1263253	Mayapur	Mayapur	Haora	Haora	West Bengal	West Bengal	22.4167	88.1167	10871
1263220	Medinipur	Medinipur	Paschim Medinipur	Paschim Medinipur	West Bengal	West Bengal	22.4211	87.3226	153349
1263148	Memari	Memari	Purba Bardhaman	Purba Bardhaman	West Bengal	West Bengal	23.1765	88.0975	44448
1263010	Mirik	Mirik	Darjeeling	Darjeeling	West Bengal	West Bengal	26.8882	88.1901	10109
1349041	Monoharpur	Monoharpur	Purba Medinipur	Purba Medinipur	West Bengal	West Bengal	22.1083	88.0789	23362
1262452	Muragacha	Muragacha	Nadia	Nadia	West Bengal	West Bengal	23.5363	88.3942	10324
1262429	Muri	मुरी	West Bengal	West Bengal	West Bengal	West Bengal	23.3707	85.8624	12744
1262412	Murshidabad	Murshidabad	Murshidabad	Murshidabad	West Bengal	West Bengal	24.1839	88.2717	39557
1262131	Naihati	Naihati	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.8940	88.4152	253221
1262092	Naksalbari	Naksalbari	Darjeeling	Darjeeling	West Bengal	West Bengal	26.6827	88.2200	57283
1262065	Nalhati	Nalhati	Birbhum	Birbhum	West Bengal	West Bengal	24.2970	87.8290	25878
13715584	Narendrapur	Narendrapur	Haora	Haora	West Bengal	West Bengal	22.6478	88.0723	7416
1261669	Navadwip	Navadwip	Nadia	Nadia	West Bengal	West Bengal	23.4067	88.3686	111123
1261077	Odlabari	Odlabari	Jalpaiguri	Jalpaiguri	West Bengal	West Bengal	26.8364	88.6294	12311
1348785	Panchla	Panchla	Haora	Haora	West Bengal	West Bengal	22.5367	88.1379	23526""",
        """1260527	Pandua	Pandua	Hugli	Hugli	West Bengal	West Bengal	23.0749	88.2864	28205
1260482	Panihati	Panihati	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.6909	88.3740	378705
1348734	Parbatipur	Parbatipur	Haora	Haora	West Bengal	West Bengal	22.6625	88.2222	8657
1260064	Patrasaer	Patrasaer	Bankura	Bankura	West Bengal	West Bengal	23.1970	87.5332	11520
1348820	Pujali	Pujali	South 24 Parganas	South 24 Parganas	West Bengal	West Bengal	22.4679	88.1452	37047
1259163	Puruliya	Puruliya	Puruliya	Puruliya	West Bengal	West Bengal	23.3306	86.3630	122533
1348789	Raghudebbati	Raghudebbati	Haora	Haora	West Bengal	West Bengal	22.5256	88.1958	12833
11018426	Raghunandanpur	Raghunandanpur	Murshidabad	Murshidabad	West Bengal	West Bengal	24.6508	87.9728	8335
1259049	Raghunathpur	Raghunathpur	Puruliya	Puruliya	West Bengal	West Bengal	23.5388	86.6735	22802
1259009	Raiganj	Raiganj	Uttar Dinajpur	Uttar Dinajpur	West Bengal	West Bengal	25.6128	88.1245	170252
1255783	Rajpur Sonarpur	Rajpur Sonarpur	South 24 Parganas	South 24 Parganas	West Bengal	West Bengal	22.4382	88.4321	424368
1258658	Ramjibanpur	Ramjibanpur	Paschim Medinipur	Paschim Medinipur	West Bengal	West Bengal	22.8282	87.6089	18318
1348671	Ramnagar	Ramnagar	Hugli	Hugli	West Bengal	West Bengal	22.7778	88.2464	5195
1258581	Rampur Hat	Rampur Hat	Birbhum	Birbhum	West Bengal	West Bengal	24.1774	87.7827	53468
1258546	Ranaghat	Ranaghat	Nadia	Nadia	West Bengal	West Bengal	23.1762	88.5667	70984
1258470	Raniganj	Raniganj	Paschim Bardhaman	Paschim Bardhaman	West Bengal	West Bengal	23.6164	87.1306	131261
1258126	Rishra	Rishra	Hugli	Hugli	West Bengal	West Bengal	22.7239	88.3456	117014
1348788	Sahapur	Sahapur	Haora	Haora	West Bengal	West Bengal	22.5244	88.1669	7883
1257751	Sainthia	Sainthia	Birbhum	Birbhum	West Bengal	West Bengal	23.9483	87.6804	43221
1257354	Sankrail	Sankrail	Haora	Haora	West Bengal	West Bengal	22.5500	88.2251	27523
1256639	Shantipur	Shantipur	Nadia	Nadia	West Bengal	West Bengal	23.2472	88.4330	149983
1256422	Shrirampur	Shrirampur	Hugli	Hugli	West Bengal	West Bengal	22.7528	88.3422	226317
1256409	Shyamnagar	Shyamnagar	Hugli	Hugli	West Bengal	West Bengal	22.8333	88.3667	441956
1256525	Siliguri	सिलीगुड़ी	Darjeeling	Darjeeling	West Bengal	West Bengal	26.7100	88.4285	515574
1256124	Singur	Singur	Hugli	Hugli	West Bengal	West Bengal	22.8092	88.2294	19402
1255955	Siuri	Siuri	Birbhum	Birbhum	West Bengal	West Bengal	23.9081	87.5277	64659
1349047	Solap	Solap	Purba Medinipur	Purba Medinipur	West Bengal	West Bengal	22.1278	88.1586	13751
1255792	Sonamukhi	Sonamukhi	Bankura	Bankura	West Bengal	West Bengal	23.3052	87.4134	28334
1348562	Srirampur	Srirampur	Hugli	Hugli	West Bengal	West Bengal	22.9485	88.0195	18682
1255211	Taki	Taki	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.5887	88.9325	40113
1255046	Tamluk	Tamluk	Purba Medinipur	Purba Medinipur	West Bengal	West Bengal	22.3008	87.9259	48646
1254912	Tarakeswar	Tarakeswar	Hugli	Hugli	West Bengal	West Bengal	22.8861	88.0136	30475
13546250	Tasti Tea Garden	Tasti Tea Garden	Alipurduar	Alipurduar	West Bengal	West Bengal	26.6482	89.1465	5568
1254309	Titagarh	Titagarh	North 24 Parganas	North 24 Parganas	West Bengal	West Bengal	22.7425	88.3733	127751
1254131	Tufanganj	Tufanganj	Cooch Behar District	Cooch Behar District	West Bengal	West Bengal	26.3169	89.6655	20420
1253880	Uluberiya	Uluberiya	Haora	Haora	West Bengal	West Bengal	22.4756	88.0990	235345"""
    )
    val towns: List<RegionPreset> by lazy {
        blocks.asSequence().flatMap { it.lineSequence() }.filter { it.isNotBlank() }.map { row ->
            val f = row.split('\t')
            require(f.size == 10)
            RegionPreset(state = f[6], district = f[4], village = f[2], lat = f[7].toDouble(), lng = f[8].toDouble(),
                publicId = f[0], nameEn = f[1], districtEn = f[3], stateEn = f[5], population = f[9].toLongOrNull() ?: 0)
        }.toList()
    }
}
