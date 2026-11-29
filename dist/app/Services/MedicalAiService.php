<?php

namespace App\Services;

use App\MedicalPost;

class MedicalAiService
{
    public static function professions(): array
    {
        return [
            ['slug' => 'doctor', 'icon' => '🩺', 'label_ar' => 'طبيب (خدمة النشر الطبي الذكي)', 'label_fr' => 'Médecin (Publication Médicale IA)', 'label_en' => 'Physician / Doctor (Medical AI)'],
            ['slug' => 'dentist', 'icon' => '🦷', 'label_ar' => 'طبيب أسنان', 'label_fr' => 'Chirurgien-dentiste', 'label_en' => 'Dentist'],
            ['slug' => 'pharmacist', 'icon' => '💊', 'label_ar' => 'صيدلي', 'label_fr' => 'Pharmacien', 'label_en' => 'Pharmacist'],
            ['slug' => 'nurse', 'icon' => '🏥', 'label_ar' => 'ممرض / شبه طبي', 'label_fr' => 'Infirmier / Paramédical', 'label_en' => 'Nurse / Paramedical'],
            ['slug' => 'professor', 'icon' => '🎓', 'label_ar' => 'أستاذ جامعي / باحث', 'label_fr' => 'Professeur universitaire / Chercheur', 'label_en' => 'University Professor / Researcher'],
            ['slug' => 'teacher', 'icon' => '📚', 'label_ar' => 'أستاذ تعليم / مربي', 'label_fr' => 'Enseignant', 'label_en' => 'Teacher / Educator'],
            ['slug' => 'engineer', 'icon' => '⚙️', 'label_ar' => 'مهندس / تقني', 'label_fr' => 'Ingénieur / Technicien', 'label_en' => 'Engineer / Technician'],
            ['slug' => 'lawyer', 'icon' => '⚖️', 'label_ar' => 'محامي / قاضي / حقوقي', 'label_fr' => 'Avocat / Magistrat / Juriste', 'label_en' => 'Lawyer / Judge / Jurist'],
            ['slug' => 'student', 'icon' => '📖', 'label_ar' => 'طالب جامعي / تلميذ', 'label_fr' => 'Étudiant', 'label_en' => 'Student'],
            ['slug' => 'merchant', 'icon' => '💼', 'label_ar' => 'تاجر / رائد أعمال', 'label_fr' => 'Commerçant / Entrepreneur', 'label_en' => 'Merchant / Entrepreneur'],
            ['slug' => 'journalist', 'icon' => '📰', 'label_ar' => 'صحفي / إعلامي', 'label_fr' => 'Journaliste / Média', 'label_en' => 'Journalist / Media'],
            ['slug' => 'civil_servant', 'icon' => '🏛️', 'label_ar' => 'موظف إداري', 'label_fr' => 'Fonctionnaire / Cadre', 'label_en' => 'Civil Servant'],
            ['slug' => 'artisan', 'icon' => '🛠️', 'label_ar' => 'حرفي / مهنة حرة', 'label_fr' => 'Artisan / Profession libérale', 'label_en' => 'Artisan / Freelancer'],
            ['slug' => 'other', 'icon' => '👤', 'label_ar' => 'مهنة أخرى / عضو', 'label_fr' => 'Autre profession / Membre', 'label_en' => 'Other Profession / Member'],
        ];
    }

    public static function validProfessionSlugs(): array
    {
        return array_map(function ($p) {
            return $p['slug'];
        }, self::professions());
    }

    public static function professionMeta(?string $slug): array
    {
        $slug = $slug ?: 'other';
        foreach (self::professions() as $p) {
            if ($p['slug'] === $slug) {
                return $p;
            }
        }
        return ['slug' => 'other', 'icon' => '👤', 'label_ar' => 'عضو', 'label_fr' => 'Membre', 'label_en' => 'Member'];
    }

    public static function specialties(): array
    {
        return [
            ['slug' => 'medecine_generale', 'icon' => '🩺', 'label_fr' => 'Médecine Générale & Interne', 'label_ar' => 'الطب العام والداخلي', 'label_en' => 'General & Internal Medicine', 'mesh' => 'internal medicine clinical practice guidelines'],
            ['slug' => 'cardiologie', 'icon' => '❤️', 'label_fr' => 'Cardiologie & Maladies Vasculaires', 'label_ar' => 'أمراض القلب والشرايين', 'label_en' => 'Cardiology & Vascular Medicine', 'mesh' => 'cardiology cardiovascular disease clinical trial'],
            ['slug' => 'pediatrie', 'icon' => '👶', 'label_fr' => 'Pédiatrie & Néonatologie', 'label_ar' => 'طب الأطفال وحديثي الولادة', 'label_en' => 'Pediatrics & Neonatology', 'mesh' => 'pediatrics child health clinical study'],
            ['slug' => 'neurologie', 'icon' => '🧠', 'label_fr' => 'Neurologie & Neurosciences', 'label_ar' => 'طب الأعصاب والدماغ', 'label_en' => 'Neurology & Neuroscience', 'mesh' => 'neurology stroke neurodegenerative therapy'],
            ['slug' => 'endocrinologie', 'icon' => '🩸', 'label_fr' => 'Endocrinologie & Diabétologie', 'label_ar' => 'الغدد الصماء والسكري', 'label_en' => 'Endocrinology & Diabetes', 'mesh' => 'diabetes mellitus endocrinology metabolic therapy'],
            ['slug' => 'oncologie', 'icon' => '🎗️', 'label_fr' => 'Oncologie & Hématologie', 'label_ar' => 'الأورام وأمراض الدم', 'label_en' => 'Oncology & Hematology', 'mesh' => 'oncology cancer immunotherapy clinical trial'],
            ['slug' => 'gastro_enterologie', 'icon' => '🔬', 'label_fr' => 'Gastro-entérologie & Hépatologie', 'label_ar' => 'الجهاز الهضمي والكبد', 'label_en' => 'Gastroenterology & Hepatology', 'mesh' => 'gastroenterology hepatology digestive disease'],
            ['slug' => 'pneumologie', 'icon' => '🫁', 'label_fr' => 'Pneumologie & Allergologie', 'label_ar' => 'الأمراض الصدرية والتنفسية', 'label_en' => 'Pulmonology & Respiratory', 'mesh' => 'pulmonology asthma copd respiratory medicine'],
            ['slug' => 'gynecologie_obstetrique', 'icon' => '🤰', 'label_fr' => 'Gynécologie & Obstétrique', 'label_ar' => 'طب النساء والتوليد', 'label_en' => 'Obstetrics & Gynecology', 'mesh' => 'obstetrics gynecology maternal health'],
            ['slug' => 'chirurgie_generale', 'icon' => '🏥', 'label_fr' => 'Chirurgie Générale & Viscérale', 'label_ar' => 'الجراحة العامة', 'label_en' => 'General Surgery', 'mesh' => 'minimally invasive surgery surgical outcomes'],
            ['slug' => 'orthopedie_rhumatologie', 'icon' => '🦴', 'label_fr' => 'Orthopédie & Rhumatologie', 'label_ar' => 'العظام والمفاصل والروماتيزم', 'label_en' => 'Orthopedics & Rheumatology', 'mesh' => 'orthopedics rheumatology arthritis joint'],
            ['slug' => 'nephrologie_urologie', 'icon' => '💧', 'label_fr' => 'Néphrologie & Urologie', 'label_ar' => 'الكلى والمسالك البولية', 'label_en' => 'Nephrology & Urology', 'mesh' => 'nephrology chronic kidney disease urology'],
            ['slug' => 'dermatologie', 'icon' => '✨', 'label_fr' => 'Dermatologie & Vénérologie', 'label_ar' => 'الأمراض الجلدية', 'label_en' => 'Dermatology', 'mesh' => 'dermatology skin disease clinical management'],
            ['slug' => 'ophtalmologie', 'icon' => '👁️', 'label_fr' => 'Ophtalmologie', 'label_ar' => 'طب وجراحة العيون', 'label_en' => 'Ophthalmology', 'mesh' => 'ophthalmology retina glaucoma vision'],
            ['slug' => 'orl', 'icon' => '👂', 'label_fr' => 'ORL & Chirurgie Cervico-Faciale', 'label_ar' => 'الأنف والأذن والحنجرة', 'label_en' => 'Otolaryngology (ENT)', 'mesh' => 'otolaryngology hearing sinusitis'],
            ['slug' => 'psychiatrie', 'icon' => '🧩', 'label_fr' => 'Psychiatrie & Santé Mentale', 'label_ar' => 'الطب النفسي والصحة العقلية', 'label_en' => 'Psychiatry & Mental Health', 'mesh' => 'psychiatry mental health depression anxiety'],
            ['slug' => 'maladies_infectieuses', 'icon' => '🦠', 'label_fr' => 'Maladies Infectieuses & Vaccinologie', 'label_ar' => 'الأمراض المعدية والأوبئة', 'label_en' => 'Infectious Diseases', 'mesh' => 'infectious diseases antimicrobial stewardship'],
            ['slug' => 'urgences_reanimation', 'icon' => '🚑', 'label_fr' => 'Urgences & Réanimation', 'label_ar' => 'الاستعجالات والإنعاش الطبي', 'label_en' => 'Emergency & Critical Care', 'mesh' => 'critical care emergency medicine sepsis'],
            ['slug' => 'radiologie', 'icon' => '🩻', 'label_fr' => 'Radiologie & Imagerie Médicale', 'label_ar' => 'الأشعة والتصوير الطبي', 'label_en' => 'Radiology & Medical Imaging', 'mesh' => 'radiology diagnostic imaging mri ct'],
            ['slug' => 'sante_publique', 'icon' => '🌍', 'label_fr' => 'Santé Publique, Nutrition & Prévention', 'label_ar' => 'الصحة العمومية والوقاية', 'label_en' => 'Public Health & Prevention', 'mesh' => 'public health preventive medicine epidemiology'],
        ];
    }

    public static function validSpecialtySlugs(): array
    {
        return array_map(function ($s) {
            return $s['slug'];
        }, self::specialties());
    }

    public static function specialtyMeta(?string $slug): array
    {
        $slug = $slug ?: 'medecine_generale';
        foreach (self::specialties() as $s) {
            if ($s['slug'] === $slug) {
                return $s;
            }
        }
        return self::specialties()[0];
    }

    public static function trustedSources(): array
    {
        return [
            ['id' => 'pubmed', 'name' => 'PubMed / NIH (National Library of Medicine)', 'domain' => 'pubmed.ncbi.nlm.nih.gov'],
            ['id' => 'europepmc', 'name' => 'Europe PMC (EMBL-EBI Biomedical Research)', 'domain' => 'europepmc.org'],
            ['id' => 'who', 'name' => 'OMS / WHO (World Health Organization)', 'domain' => 'who.int'],
            ['id' => 'custom_url', 'name' => 'Lien médical vérifié (NEJM, Lancet, BMJ, JAMA, Inserm, HAS, Mayo Clinic...)', 'domain' => 'multiple'],
        ];
    }

    public static function isTrustedMedicalUrl(string $url): bool
    {
        $host = strtolower((string) parse_url($url, PHP_URL_HOST));
        if ($host === '') {
            return false;
        }
        $trustedDomains = [
            'pubmed.ncbi.nlm.nih.gov',
            'ncbi.nlm.nih.gov',
            'nih.gov',
            'europepmc.org',
            'ebi.ac.uk',
            'who.int',
            'nejm.org',
            'thelancet.com',
            'jamanetwork.com',
            'bmj.com',
            'mayoclinic.org',
            'inserm.fr',
            'pasteur.fr',
            'has-sante.fr',
            'vidal.fr',
            'cochranelibrary.com',
            'medscape.com',
            'msdmanuals.com',
            'nature.com',
            'ahajournals.org',
            'escardio.org',
        ];
        foreach ($trustedDomains as $domain) {
            if ($host === $domain || substr($host, -strlen('.' . $domain)) === '.' . $domain) {
                return true;
            }
        }
        return false;
    }

    public static function normalizeSearchText(string $s): string
    {
        $lower = mb_strtolower(trim($s), 'UTF-8');
        $map = [
            'é' => 'e', 'è' => 'e', 'ê' => 'e', 'ë' => 'e',
            'à' => 'a', 'â' => 'a', 'ä' => 'a',
            'î' => 'i', 'ï' => 'i',
            'ô' => 'o', 'ö' => 'o', 'œ' => 'oe',
            'ù' => 'u', 'û' => 'u', 'ü' => 'u',
            'ç' => 'c',
            'أ' => 'ا', 'إ' => 'ا', 'آ' => 'ا', 'ة' => 'ه', 'ى' => 'ي',
        ];
        $clean = strtr($lower, $map);
        $clean = preg_replace('/[\x{0640}\x{064B}-\x{065F}\x{0670}]/u', '', $clean);
        return trim($clean);
    }

    /**
     * Infer best medical specialty + English PubMed MeSH + French search synonyms from any AR/FR/EN medical topic.
     */
    public static function analyzeMedicalTopic(string $rawQuery, string $fallbackSpecialty = 'medecine_generale'): array
    {
        $norm = self::normalizeSearchText($rawQuery);
        $lexicon = [
            ['keys' => ['diabete', 'diabetes', 'glycemie', 'insuline', 'سكر', 'انسولين', 'غدد', 'thyroide', 'thyroid', 'درقيه', 'obesite', 'سمنه'], 'spec' => 'endocrinologie', 'mesh' => 'diabetes mellitus glycemic management clinical trial', 'fr' => ['diabète', 'diabete', 'glycémie', 'insuline', 'endocrinologie']],
            ['keys' => ['hypertension', 'hta', 'tension arterielle', 'ضغط الدم', 'ارتفاع الضغط'], 'spec' => 'cardiologie', 'mesh' => 'hypertension blood pressure cardiovascular management', 'fr' => ['hypertension', 'artérielle', 'tension', 'cardiologie']],
            ['keys' => ['infarctus', 'cardiaque', 'coeur', 'coronarien', 'arythmie', 'fibrillation', 'قلب', 'شرايين', 'ذبحه'], 'spec' => 'cardiologie', 'mesh' => 'heart failure myocardial infarction cardiology clinical study', 'fr' => ['cardiaque', 'infarctus', 'cardiovasculaire', 'cardiologie']],
            ['keys' => ['avc', 'accident vasculaire', 'stroke', 'epilepsie', 'migraine', 'alzheimer', 'parkinson', 'sclerose', 'اعصاب', 'دماغ', 'جلطه', 'صرع', 'زهايمر', 'صداع'], 'spec' => 'neurologie', 'mesh' => 'stroke neurology neurodegenerative clinical management', 'fr' => ['neurologie', 'cérébral', 'avc', 'migraine', 'alzheimer']],
            ['keys' => ['asthme', 'asthma', 'bpco', 'copd', 'pneumonie', 'poumon', 'bronchite', 'ربو', 'رئه', 'صدريه', 'تنفس'], 'spec' => 'pneumologie', 'mesh' => 'asthma copd pulmonary respiratory therapy', 'fr' => ['asthme', 'pulmonaire', 'respiratoire', 'pneumologie']],
            ['keys' => ['cancer', 'tumeur', 'oncologie', 'chimiotherapie', 'immunotherapie', 'leucemie', 'lymphome', 'سرطان', 'اورام', 'لوكيميا'], 'spec' => 'oncologie', 'mesh' => 'cancer oncology immunotherapy clinical trial', 'fr' => ['cancer', 'oncologie', 'tumeur', 'immunothérapie']],
            ['keys' => ['estomac', 'gastrite', 'ulcere', 'foie', 'hepatite', 'cirrhose', 'colon', 'crohn', 'معده', 'كبد', 'قولون', 'هضمي'], 'spec' => 'gastro_enterologie', 'mesh' => 'gastroenterology hepatology inflammatory bowel disease', 'fr' => ['hépatite', 'foie', 'digestif', 'gastro']],
            ['keys' => ['rein', 'renal', 'dialyse', 'urologie', 'prostate', 'calcul', 'كلي', 'غسيل الكلي', 'مسالك', 'بروستات'], 'spec' => 'nephrologie_urologie', 'mesh' => 'chronic kidney disease nephrology urology clinical study', 'fr' => ['rénale', 'rein', 'néphrologie', 'urologie']],
            ['keys' => ['grossesse', 'accouchement', 'enceinte', 'cesarienne', 'gynecologie', 'ovaires', 'حمل', 'ولاده', 'نساء', 'توليد'], 'spec' => 'gynecologie_obstetrique', 'mesh' => 'pregnancy maternal health obstetrics gynecology', 'fr' => ['grossesse', 'obstétrique', 'maternelle', 'gynécologie']],
            ['keys' => ['pediatrie', 'enfant', 'nourrisson', 'neonatal', 'اطفال', 'رضع', 'حديثي الولاده'], 'spec' => 'pediatrie', 'mesh' => 'pediatrics child health neonatal clinical study', 'fr' => ['pédiatrie', 'enfant', 'nourrisson']],
            ['keys' => ['arthrose', 'arthrite', 'rhumatisme', 'fracture', 'osteoporose', 'genou', 'rachis', 'عظام', 'مفاصل', 'روماتيزم', 'هشاشه'], 'spec' => 'orthopedie_rhumatologie', 'mesh' => 'osteoarthritis rheumatology orthopedic clinical trial', 'fr' => ['arthrose', 'rhumatologie', 'orthopédie', 'articulaire']],
            ['keys' => ['psoriasis', 'eczema', 'acne', 'melanome', 'peau', 'dermatite', 'جلد', 'اكزيما', 'صدفيه'], 'spec' => 'dermatologie', 'mesh' => 'dermatology psoriasis atopic dermatitis therapy', 'fr' => ['dermatologie', 'cutané', 'psoriasis', 'eczéma']],
            ['keys' => ['glaucome', 'cataracte', 'retine', 'ophtalmologie', 'vision', 'عيون', 'قرنيه', 'شبكيه', 'ماء ابيض'], 'spec' => 'ophtalmologie', 'mesh' => 'ophthalmology glaucoma retina cataract', 'fr' => ['ophtalmologie', 'rétine', 'glaucome']],
            ['keys' => ['otite', 'sinusite', 'vertige', 'acouphene', 'orl', 'اذن', 'انف', 'حنجره', 'جيوب'], 'spec' => 'orl', 'mesh' => 'otolaryngology sinusitis hearing loss', 'fr' => ['orl', 'sinusite', 'otite', 'audition']],
            ['keys' => ['depression', 'anxiete', 'bipolarite', 'schizophrenie', 'autisme', 'sommeil', 'اكتئاب', 'قلق', 'نفسي', 'توحد'], 'spec' => 'psychiatrie', 'mesh' => 'depression anxiety psychiatry mental health therapy', 'fr' => ['dépression', 'anxiété', 'psychiatrie', 'mentale']],
            ['keys' => ['infection', 'sepsis', 'antibiotique', 'virus', 'tuberculose', 'vih', 'عدوي', 'مضاد حيوي', 'بكتيريا', 'فيروس'], 'spec' => 'maladies_infectieuses', 'mesh' => 'infectious diseases antimicrobial resistance clinical study', 'fr' => ['infection', 'infectieuses', 'antibiotique']],
            ['keys' => ['urgence', 'reanimation', 'choc septique', 'intubation', 'استعجالات', 'انعاش', 'طوارئ'], 'spec' => 'urgences_reanimation', 'mesh' => 'critical care emergency medicine resuscitation', 'fr' => ['urgence', 'réanimation', 'soins intensifs']],
            ['keys' => ['irm', 'scanner', 'echographie', 'radiologie', 'اشعه', 'رنين', 'سكانير'], 'spec' => 'radiologie', 'mesh' => 'diagnostic imaging mri ct radiology', 'fr' => ['imagerie', 'irm', 'radiologie']],
            ['keys' => ['chirurgie', 'laparoscopie', 'appendicite', 'hernie', 'جراحه', 'منظار', 'فتق'], 'spec' => 'chirurgie_generale', 'mesh' => 'minimally invasive surgery clinical outcomes', 'fr' => ['chirurgie', 'chirurgicale', 'laparoscopie']],
            ['keys' => ['vitamine', 'nutrition', 'vaccin', 'prevention', 'anemie', 'fer', 'فيتامين', 'تغذيه', 'وقايه', 'فقر الدم', 'مناعه'], 'spec' => 'sante_publique', 'mesh' => 'preventive medicine nutrition micronutrient public health', 'fr' => ['nutrition', 'vitamine', 'prévention', 'anémie']],
        ];

        foreach ($lexicon as $entry) {
            foreach ($entry['keys'] as $kw) {
                if ($norm !== '' && mb_strpos($norm, $kw) !== false) {
                    return [
                        'matched' => true,
                        'specialty' => $entry['spec'],
                        'mesh' => $entry['mesh'],
                        'fr_terms' => $entry['fr'],
                    ];
                }
            }
        }

        $specSlug = in_array($fallbackSpecialty, self::validSpecialtySlugs(), true) ? $fallbackSpecialty : 'medecine_generale';
        return [
            'matched' => false,
            'specialty' => $specSlug,
            'mesh' => '',
            'fr_terms' => $norm !== '' ? [$norm] : [],
        ];
    }

    /**
     * Fetch 1..N real medical articles from PubMed, EuropePMC, WHO, or a verified medical URL.
     */
    public static function fetchFromTrustedSource(string $sourceId, string $specialtySlug, string $customQuery = '', int $count = 1, string $customUrl = ''): array
    {
        $count = max(1, min(5, $count));
        $topicInfo = self::analyzeMedicalTopic($customQuery, $specialtySlug);
        $effectiveSpecSlug = ($customQuery !== '' && $topicInfo['matched']) ? $topicInfo['specialty'] : $specialtySlug;
        $specMeta = self::specialtyMeta($effectiveSpecSlug);

        if ($sourceId === 'custom_url' && trim($customUrl) !== '') {
            if (!self::isTrustedMedicalUrl($customUrl)) {
                return [
                    'ok' => false,
                    'error' => 'الرابط غير ضمن قائمة المواقع الطبية الموثوقة المعتمدة (PubMed, OMS/WHO, NIH, EuropePMC, Lancet, NEJM, BMJ, JAMA, Inserm, HAS, Mayo Clinic...).',
                ];
            }
            $doc = self::fetchArticleFromTrustedUrl($customUrl);
            if (!$doc['ok']) {
                return $doc;
            }
            return ['ok' => true, 'articles' => [$doc['article']], 'inferred_specialty' => $effectiveSpecSlug];
        }

        $rawTrim = trim($customQuery);
        if ($rawTrim === '') {
            $searchTerms = $specMeta['mesh'];
        } elseif ($topicInfo['matched'] && !empty($topicInfo['mesh'])) {
            $translatedQ = self::translateQueryToEnglishMesh($rawTrim, $topicInfo['mesh']);
            $searchTerms = $translatedQ ?: $topicInfo['mesh'];
        } else {
            $asciiCandidate = self::normalizeSearchText($rawTrim);
            $translatedQ = self::translateQueryToEnglishMesh($rawTrim, $asciiCandidate ?: $specMeta['mesh']);
            $searchTerms = $translatedQ ?: ($asciiCandidate ?: $specMeta['mesh']);
        }

        if ($sourceId === 'europepmc') {
            $res = self::fetchEuropePmc($searchTerms, $count);
            if ($res['ok'] && !empty($res['articles'])) {
                $res['inferred_specialty'] = $effectiveSpecSlug;
                return $res;
            }
        }

        if ($sourceId === 'who') {
            $res = self::fetchWhoNews($count);
            if ($res['ok'] && !empty($res['articles'])) {
                $res['inferred_specialty'] = $effectiveSpecSlug;
                return $res;
            }
        }

        // Default & primary: PubMed / NCBI E-Utilities
        $pubRes = self::fetchPubMed($searchTerms, $count);
        if ($pubRes['ok'] && !empty($pubRes['articles'])) {
            $pubRes['inferred_specialty'] = $effectiveSpecSlug;
            return $pubRes;
        }

        // Retry PubMed with lexicon MeSH if AI-translated query was too narrow
        if (!empty($topicInfo['mesh']) && $topicInfo['mesh'] !== $searchTerms) {
            $pubRetry = self::fetchPubMed($topicInfo['mesh'], $count);
            if ($pubRetry['ok'] && !empty($pubRetry['articles'])) {
                $pubRetry['inferred_specialty'] = $effectiveSpecSlug;
                return $pubRetry;
            }
        }

        // Secondary fallback to EuropePMC using actual search terms first, then specialty MeSH
        $epmcSearch = self::fetchEuropePmc($searchTerms, $count);
        if ($epmcSearch['ok'] && !empty($epmcSearch['articles'])) {
            $epmcSearch['inferred_specialty'] = $effectiveSpecSlug;
            return $epmcSearch;
        }

        $epmcFallback = self::fetchEuropePmc($specMeta['mesh'], $count);
        if ($epmcFallback['ok'] && !empty($epmcFallback['articles'])) {
            $epmcFallback['inferred_specialty'] = $effectiveSpecSlug;
            return $epmcFallback;
        }

        return [
            'ok' => false,
            'error' => 'تعذر الاتصال مؤقتاً بواجهة المصادر الطبية الموثوقة (PubMed / EuropePMC). يرجى المحاولة بعد لحظات أو لصق نص/رابط الدراسة الطبية مباشرة.',
        ];
    }

    private static function translateQueryToEnglishMesh(string $query, string $fallback): string
    {
        if (!OpenRouterAiService::isConfigured()) {
            return $fallback;
        }
        $resp = OpenRouterAiService::chatCompletion([
            ['role' => 'system', 'content' => 'Translate the user medical topic from any language into 2 to 5 concise English PubMed MeSH search keywords ONLY. Output plain keywords only, no quotes or punctuation.'],
            ['role' => 'user', 'content' => $query],
        ], null, 0.2, 60, 12);

        if (!empty($resp['ok']) && !empty($resp['content'])) {
            $clean = trim(preg_replace('/[^a-zA-Z0-9\s\-]/', ' ', OpenRouterAiService::stripReasoningTags($resp['content'])));
            if ($clean !== '') {
                return $clean;
            }
        }
        return $fallback;
    }

    private static function fetchPubMed(string $query, int $count): array
    {
        $esearchUrl = 'https://eutils.ncbi.nlm.nih.gov/entrez/eutils/esearch.fcgi?' . http_build_query([
            'db' => 'pubmed',
            'term' => $query . ' AND hasabstract[text]',
            'retmax' => $count,
            'sort' => 'date',
            'retmode' => 'json',
        ]);

        $searchHttp = self::httpGet($esearchUrl, 12);
        if ($searchHttp['status'] !== 200 || empty($searchHttp['body'])) {
            return ['ok' => false, 'error' => 'PubMed search unreachable'];
        }

        $searchJson = json_decode($searchHttp['body'], true);
        $idList = $searchJson['esearchresult']['idlist'] ?? [];
        if (empty($idList)) {
            return ['ok' => false, 'error' => 'No PubMed articles matched'];
        }

        $efetchUrl = 'https://eutils.ncbi.nlm.nih.gov/entrez/eutils/efetch.fcgi?' . http_build_query([
            'db' => 'pubmed',
            'id' => implode(',', $idList),
            'retmode' => 'xml',
        ]);

        $xmlHttp = self::httpGet($efetchUrl, 15);
        if ($xmlHttp['status'] !== 200 || empty($xmlHttp['body'])) {
            return ['ok' => false, 'error' => 'PubMed efetch unreachable'];
        }

        libxml_use_internal_errors(true);
        $xml = simplexml_load_string($xmlHttp['body']);
        if (!$xml) {
            return ['ok' => false, 'error' => 'Invalid PubMed XML'];
        }

        $articles = [];
        foreach ($xml->PubmedArticle as $item) {
            $medline = $item->MedlineCitation;
            $pmid = (string) ($medline->PMID ?? '');
            $art = $medline->Article;
            if (!$art) {
                continue;
            }
            $title = trim(strip_tags((string) $art->ArticleTitle));
            $abstractParts = [];
            if (isset($art->Abstract->AbstractText)) {
                foreach ($art->Abstract->AbstractText as $abNode) {
                    $label = (string) ($abNode['Label'] ?? '');
                    $txt = trim(strip_tags($abNode->asXML()));
                    if ($txt !== '') {
                        $abstractParts[] = ($label !== '' ? ($label . ': ') : '') . $txt;
                    }
                }
            }
            $abstract = implode("\n\n", $abstractParts);
            if ($title === '' && $abstract === '') {
                continue;
            }

            $journal = trim((string) ($art->Journal->Title ?? 'PubMed Indexed Journal'));
            $year = trim((string) ($art->Journal->JournalIssue->PubDate->Year ?? date('Y')));

            $authorNames = [];
            if (isset($art->AuthorList->Author)) {
                $idx = 0;
                foreach ($art->AuthorList->Author as $au) {
                    $ln = trim((string) ($au->LastName ?? ''));
                    $fn = trim((string) ($au->Initials ?? ''));
                    if ($ln !== '') {
                        $authorNames[] = trim($ln . ' ' . $fn);
                    }
                    if (++$idx >= 4) {
                        break;
                    }
                }
            }
            $authors = !empty($authorNames) ? (implode(', ', $authorNames) . (count($art->AuthorList->Author) > 4 ? ' et al.' : '')) : null;

            $doi = null;
            if (isset($item->PubmedData->ArticleIdList->ArticleId)) {
                foreach ($item->PubmedData->ArticleIdList->ArticleId as $aid) {
                    if ((string) ($aid['IdType'] ?? '') === 'doi') {
                        $doi = trim((string) $aid);
                        break;
                    }
                }
            }

            $articles[] = [
                'title' => $title,
                'abstract' => $abstract ?: $title,
                'source_name' => 'PubMed / NIH' . ($journal ? ' — ' . $journal : ''),
                'source_url' => $pmid !== '' ? "https://pubmed.ncbi.nlm.nih.gov/{$pmid}/" : 'https://pubmed.ncbi.nlm.nih.gov/',
                'journal' => $journal,
                'authors' => $authors,
                'doi' => $doi,
                'published_date' => $year,
                'original_language' => 'en',
            ];
        }

        return ['ok' => !empty($articles), 'articles' => $articles];
    }

    private static function fetchEuropePmc(string $query, int $count): array
    {
        $url = 'https://www.ebi.ac.uk/europepmc/webservices/rest/search?' . http_build_query([
            'query' => $query . ' AND HAS_ABSTRACT:Y',
            'resultType' => 'core',
            'pageSize' => $count,
            'sort' => 'P_PDATE_D desc',
            'format' => 'json',
        ]);

        $http = self::httpGet($url, 14);
        if ($http['status'] !== 200 || empty($http['body'])) {
            return ['ok' => false, 'error' => 'EuropePMC unreachable'];
        }

        $json = json_decode($http['body'], true);
        $list = $json['resultList']['result'] ?? [];
        $articles = [];

        foreach ($list as $row) {
            $title = trim(strip_tags((string) ($row['title'] ?? '')));
            $abstract = trim(strip_tags((string) ($row['abstractText'] ?? '')));
            if ($title === '') {
                continue;
            }
            $pmid = $row['pmid'] ?? null;
            $id = $row['id'] ?? '';
            $src = $row['source'] ?? 'MED';
            $journal = $row['journalInfo']['journal']['title'] ?? ($row['journalTitle'] ?? 'Europe PMC');
            $sourceUrl = $pmid
                ? "https://pubmed.ncbi.nlm.nih.gov/{$pmid}/"
                : "https://europepmc.org/article/{$src}/{$id}";

            $articles[] = [
                'title' => $title,
                'abstract' => $abstract ?: $title,
                'source_name' => 'Europe PMC — ' . $journal,
                'source_url' => $sourceUrl,
                'journal' => $journal,
                'authors' => $row['authorString'] ?? null,
                'doi' => $row['doi'] ?? null,
                'published_date' => $row['firstPublicationDate'] ?? ($row['pubYear'] ?? date('Y')),
                'original_language' => $row['language'] ?? 'en',
            ];
        }

        return ['ok' => !empty($articles), 'articles' => $articles];
    }

    private static function fetchWhoNews(int $count): array
    {
        $http = self::httpGet('https://www.who.int/rss-feeds/news-english.xml', 12);
        if ($http['status'] !== 200 || empty($http['body'])) {
            return ['ok' => false, 'error' => 'WHO RSS unreachable'];
        }

        libxml_use_internal_errors(true);
        $xml = simplexml_load_string($http['body']);
        if (!$xml || !isset($xml->channel->item)) {
            return ['ok' => false, 'error' => 'Invalid WHO RSS'];
        }

        $articles = [];
        $i = 0;
        foreach ($xml->channel->item as $item) {
            $title = trim(strip_tags((string) ($item->title ?? '')));
            $desc = trim(strip_tags((string) ($item->description ?? '')));
            $link = trim((string) ($item->link ?? 'https://www.who.int'));
            $pubDate = trim((string) ($item->pubDate ?? ''));
            if ($title === '') {
                continue;
            }
            $articles[] = [
                'title' => $title,
                'abstract' => $desc ?: $title,
                'source_name' => 'OMS / WHO (World Health Organization)',
                'source_url' => $link,
                'journal' => 'WHO Official Disease & Health News',
                'authors' => 'World Health Organization (WHO)',
                'doi' => null,
                'published_date' => $pubDate ? substr($pubDate, 0, 16) : date('Y'),
                'original_language' => 'en',
            ];
            if (++$i >= $count) {
                break;
            }
        }

        return ['ok' => !empty($articles), 'articles' => $articles];
    }

    private static function fetchArticleFromTrustedUrl(string $url): array
    {
        // If it's a PubMed URL like https://pubmed.ncbi.nlm.nih.gov/38123456/, fetch clean XML via E-Utilities!
        if (preg_match('#pubmed\.ncbi\.nlm\.nih\.gov/(\d+)#i', $url, $m)) {
            $pmid = $m[1];
            $efetchUrl = "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/efetch.fcgi?db=pubmed&id={$pmid}&retmode=xml";
            $xmlHttp = self::httpGet($efetchUrl, 14);
            if ($xmlHttp['status'] === 200 && !empty($xmlHttp['body'])) {
                libxml_use_internal_errors(true);
                $xml = simplexml_load_string($xmlHttp['body']);
                if ($xml && isset($xml->PubmedArticle[0])) {
                    $art = $xml->PubmedArticle[0]->MedlineCitation->Article;
                    $title = trim(strip_tags((string) ($art->ArticleTitle ?? '')));
                    $abs = [];
                    if (isset($art->Abstract->AbstractText)) {
                        foreach ($art->Abstract->AbstractText as $ab) {
                            $abs[] = trim(strip_tags($ab->asXML()));
                        }
                    }
                    return [
                        'ok' => true,
                        'article' => [
                            'title' => $title,
                            'abstract' => implode("\n\n", $abs) ?: $title,
                            'source_name' => 'PubMed / NIH',
                            'source_url' => "https://pubmed.ncbi.nlm.nih.gov/{$pmid}/",
                            'journal' => trim((string) ($art->Journal->Title ?? 'PubMed')),
                            'authors' => null,
                            'doi' => null,
                            'published_date' => trim((string) ($art->Journal->JournalIssue->PubDate->Year ?? date('Y'))),
                            'original_language' => 'auto',
                        ],
                    ];
                }
            }
        }

        $http = self::httpGet($url, 14);
        if ($http['status'] < 200 || $http['status'] >= 400 || empty($http['body'])) {
            return ['ok' => false, 'error' => 'تعذر قراءة الصفحة الطبية من الرابط المحدد.'];
        }

        $html = $http['body'];
        $title = '';
        if (preg_match('/<meta[^>]+property=["\']og:title["\'][^>]+content=["\']([^"\']+)["\']/i', $html, $m)) {
            $title = html_entity_decode(trim($m[1]), ENT_QUOTES | ENT_HTML5, 'UTF-8');
        } elseif (preg_match('/<title[^>]*>(.*?)<\/title>/is', $html, $m)) {
            $title = html_entity_decode(trim(strip_tags($m[1])), ENT_QUOTES | ENT_HTML5, 'UTF-8');
        }

        $desc = '';
        if (preg_match('/<meta[^>]+(?:name|property)=["\'](?:description|og:description|citation_abstract)["\'][^>]+content=["\']([^"\']+)["\']/i', $html, $m)) {
            $desc = html_entity_decode(trim($m[1]), ENT_QUOTES | ENT_HTML5, 'UTF-8');
        }

        // Extract paragraph text for richer clinical context
        $cleanBody = preg_replace('/<(script|style|nav|header|footer)[^>]*>.*?<\/\1>/is', ' ', $html);
        $paragraphs = [];
        if (preg_match_all('/<p[^>]*>(.*?)<\/p>/is', $cleanBody, $pm)) {
            foreach ($pm[1] as $pHtml) {
                $pTxt = trim(preg_replace('/\s+/', ' ', html_entity_decode(strip_tags($pHtml), ENT_QUOTES | ENT_HTML5, 'UTF-8')));
                if (mb_strlen($pTxt) >= 60) {
                    $paragraphs[] = $pTxt;
                }
                if (count($paragraphs) >= 8) {
                    break;
                }
            }
        }

        $combined = trim(($desc ? $desc . "\n\n" : '') . implode("\n\n", $paragraphs));
        if ($title === '' && $combined === '') {
            return ['ok' => false, 'error' => 'لم يتم العثور على محتوى طبي قابل للاستخلاص في هذا الرابط.'];
        }

        $host = parse_url($url, PHP_URL_HOST) ?: 'Source Médicale';
        return [
            'ok' => true,
            'article' => [
                'title' => $title ?: 'Publication médicale vérifiée',
                'abstract' => mb_substr($combined ?: $title, 0, 4500),
                'source_name' => $host,
                'source_url' => $url,
                'journal' => $host,
                'authors' => null,
                'doi' => null,
                'published_date' => date('Y'),
                'original_language' => 'auto',
            ],
        ];
    }

    /**
     * Translate & synthesize a medical article from ANY language into structured French via OpenRouter AI.
     */
    public static function translateAndSynthesizeToFrench(array $rawArticle, string $requestedSpecialty = 'medecine_generale', ?string $preferredModel = null): array
    {
        $specMeta = self::specialtyMeta($requestedSpecialty);
        $validSlugs = implode(', ', self::validSpecialtySlugs());

        $origTitle = trim((string) ($rawArticle['title'] ?? ''));
        $origAbstract = trim((string) ($rawArticle['abstract'] ?? ''));
        $sourceName = trim((string) ($rawArticle['source_name'] ?? 'PubMed / NIH'));
        $sourceUrl = trim((string) ($rawArticle['source_url'] ?? ''));

        $system = "Tu es un médecin rédacteur scientifique francophone senior pour le portail médical SETIFBOOK Algérie. "
            . "Ta mission est de traduire fidèlement et de synthétiser une publication médicale issue d'une source médicale fiable "
            . "(quelle que soit sa langue d'origine : anglais, arabe, espagnol, allemand, chinois, etc.) "
            . "UNIQUEMENT EN FRANÇAIS MÉDICAL CLAIR, RIGOUREUX ET PROFESSIONNEL.\n"
            . "Retourne UNIQUEMENT un objet JSON valide respectant exactement cette structure :\n"
            . "{\n"
            . "  \"title_fr\": \"Titre médical traduit en français (clair et précis, max 220 caractères)\",\n"
            . "  \"summary_fr\": \"Synthèse médicale complète en français structurée avec sous-titres (Contexte & Objectif, Principaux résultats scientifiques, Implications pour la pratique clinique) — 3 paragraphes\",\n"
            . "  \"key_points_fr\": [\"Point clé clinique 1 en français\", \"Point clé 2 en français\", \"Point clé 3 en français\"],\n"
            . "  \"detected_language\": \"Code langue d'origine (ex: en, ar, es, de, fr)\",\n"
            . "  \"specialty\": \"Slug exact parmi: {$validSlugs}\"\n"
            . "}";

        $userPrompt = "Spécialité ciblée : {$specMeta['label_fr']} ({$specMeta['slug']})\n"
            . "Source officielle : {$sourceName}\n"
            . "Titre original : {$origTitle}\n\n"
            . "Contenu / Résumé original à traduire et synthétiser en FRANÇAIS :\n"
            . mb_substr($origAbstract, 0, 3800);

        $resp = OpenRouterAiService::chatCompletion([
            ['role' => 'system', 'content' => $system],
            ['role' => 'user', 'content' => $userPrompt],
        ], $preferredModel, 0.35, 1900, 42);

        if (!$resp['ok'] && OpenRouterAiService::isConfigured() && $preferredModel !== 'openrouter/free') {
            // If the configured model is momentarily rate-limited on OpenRouter, retry automatically with openrouter/free router
            $resp = OpenRouterAiService::chatCompletion([
                ['role' => 'system', 'content' => $system],
                ['role' => 'user', 'content' => $userPrompt],
            ], 'openrouter/free', 0.35, 1900, 38);
        }

        if (!$resp['ok']) {
            return $resp;
        }

        $parsed = OpenRouterAiService::extractJsonObject($resp['content']);
        if (!is_array($parsed) || empty($parsed['title_fr']) || empty($parsed['summary_fr'])) {
            // If model returned plain French text instead of JSON, wrap cleanly
            $plain = trim(OpenRouterAiService::stripReasoningTags($resp['content']));
            if ($plain === '') {
                return ['ok' => false, 'error' => 'تعذر استخراج الترجمة الطبية الفرنسية من النموذج الذكي.'];
            }
            $lines = array_values(array_filter(array_map('trim', explode("\n", $plain))));
            $titleFr = mb_substr(ltrim($lines[0] ?? $origTitle, '#* '), 0, 260);
            return [
                'ok' => true,
                'model' => $resp['model'],
                'title_fr' => $titleFr,
                'summary_fr' => $plain,
                'key_points_fr' => [],
                'original_language' => $rawArticle['original_language'] ?? 'en',
                'specialty' => $specMeta['slug'],
            ];
        }

        $chosenSpec = (string) ($parsed['specialty'] ?? $specMeta['slug']);
        if (!in_array($chosenSpec, self::validSpecialtySlugs(), true)) {
            $chosenSpec = $specMeta['slug'];
        }

        $keyPoints = [];
        if (!empty($parsed['key_points_fr']) && is_array($parsed['key_points_fr'])) {
            foreach ($parsed['key_points_fr'] as $kp) {
                if (is_string($kp) && trim($kp) !== '') {
                    $keyPoints[] = trim($kp);
                }
            }
        }

        return [
            'ok' => true,
            'model' => $resp['model'],
            'title_fr' => mb_substr(trim((string) $parsed['title_fr']), 0, 420),
            'summary_fr' => trim((string) $parsed['summary_fr']),
            'key_points_fr' => array_slice($keyPoints, 0, 5),
            'original_language' => mb_substr(trim((string) ($parsed['detected_language'] ?? ($rawArticle['original_language'] ?? 'en'))), 0, 30),
            'specialty' => $chosenSpec,
        ];
    }

    /**
     * Format a MedicalPost as a rich French social-feed post body so followers on Feed, Pages, or Groups read it cleanly.
     */
    public static function formatSocialPostBody(MedicalPost $mp): string
    {
        $spec = self::specialtyMeta($mp->specialty);
        $parts = [];
        $parts[] = "🩺 [{$spec['label_fr']}] — {$mp->title_fr}";
        $parts[] = "";
        $parts[] = $mp->summary_fr;

        $kps = $mp->decodedKeyPoints();
        if (!empty($kps)) {
            $parts[] = "";
            $parts[] = "🔬 Points clés à retenir :";
            foreach ($kps as $kp) {
                $parts[] = "• " . $kp;
            }
        }

        $parts[] = "";
        $srcLine = "📚 Source médicale vérifiée : " . ($mp->source_name ?: 'PubMed / NIH');
        if ($mp->journal && strpos($srcLine, $mp->journal) === false) {
            $srcLine .= " ({$mp->journal})";
        }
        $parts[] = $srcLine;
        if ($mp->source_url) {
            $parts[] = "🔗 Référence : " . $mp->source_url;
        }
        $parts[] = "#Médecine #Algérie #" . preg_replace('/[^a-zA-Z0-9À-ÿ]/u', '', ucwords(str_replace('_', ' ', $mp->specialty)));

        return implode("\n", $parts);
    }

    public static function serialize(MedicalPost $mp): array
    {
        $spec = self::specialtyMeta($mp->specialty);
        return [
            'id' => (int) $mp->id,
            'post_id' => $mp->post_id ? (int) $mp->post_id : null,
            'specialty' => $mp->specialty,
            'specialty_meta' => $spec,
            'title_fr' => $mp->title_fr,
            'summary_fr' => $mp->summary_fr,
            'key_points_fr' => $mp->decodedKeyPoints(),
            'original_title' => $mp->original_title,
            'original_language' => $mp->original_language ?: 'en',
            'source_name' => $mp->source_name,
            'source_url' => $mp->source_url,
            'journal' => $mp->journal,
            'authors' => $mp->authors,
            'doi' => $mp->doi,
            'published_at_source' => $mp->published_at_source,
            'ai_model' => $mp->ai_model,
            'views_count' => (int) $mp->views_count,
            'doctor' => $mp->relationLoaded('doctor') && $mp->doctor ? $mp->doctor->toSummaryArray() : null,
            'created_at' => $mp->created_at ? $mp->created_at->toIso8601String() : null,
        ];
    }

    private static function httpGet(string $url, int $timeoutSec = 14): array
    {
        $ua = 'SETIFBOOK-MedicalPortal/2.2 (+https://algeriabook.onrender.com; contact: dr.saoudi)';
        if (function_exists('curl_init')) {
            $ch = curl_init($url);
            curl_setopt_array($ch, [
                CURLOPT_RETURNTRANSFER => true,
                CURLOPT_FOLLOWLOCATION => true,
                CURLOPT_MAXREDIRS => 4,
                CURLOPT_TIMEOUT => $timeoutSec,
                CURLOPT_CONNECTTIMEOUT => 8,
                CURLOPT_USERAGENT => $ua,
                CURLOPT_HTTPHEADER => ['Accept: application/json, application/xml, text/xml, text/html, */*'],
            ]);
            $body = curl_exec($ch);
            $status = (int) curl_getinfo($ch, CURLINFO_HTTP_CODE);
            $err = curl_error($ch);
            curl_close($ch);
            return [
                'status' => $status,
                'body' => is_string($body) ? $body : '',
                'error' => $err ?: null,
            ];
        }

        $ctx = stream_context_create([
            'http' => [
                'method' => 'GET',
                'header' => "User-Agent: {$ua}\r\nAccept: */*\r\n",
                'timeout' => $timeoutSec,
                'ignore_errors' => true,
            ],
        ]);
        $body = @file_get_contents($url, false, $ctx);
        $status = 0;
        if (isset($http_response_header[0]) && preg_match('/\s(\d{3})\s/', $http_response_header[0], $m)) {
            $status = (int) $m[1];
        }
        return [
            'status' => $status,
            'body' => is_string($body) ? $body : '',
            'error' => $body === false ? 'GET failed' : null,
        ];
    }
}
