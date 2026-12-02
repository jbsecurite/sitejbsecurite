package fr.jbsecurite.frontoffice.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Les pages Nos Prestations, Notre Équipe et Devis &amp; Contact, telles
 * qu'elles apparaissent dans l'Éditeur Front-End. Les valeurs par défaut sont
 * exactement les textes historiquement codés en dur dans les templates.
 */
public final class PageTextSchemas {

    public static final String PRESTATIONS_SLUG = "prestations";
    public static final String EQUIPE_SLUG = "equipe";
    public static final String CONTACT_SLUG = "contact";
    public static final String INFOS_SLUG = "infos";

    private static final int LINE = 160;
    private static final int TEXT = 700;

    public static final PageTextSchema PRESTATIONS = new PageTextSchema(PRESTATIONS_SLUG, "Nos Prestations",
            "/nos-prestations.html", "nos-prestations", List.of(
            section("Introduction & Bandeau", "Accroche de la page, bandeau d'habilitation et encart « Cellule Devis »")
                    .line("introTitle", "Titre H1 (début)", "Nos Solutions de")
                    .line("introHighlight", "Titre H1 (fin, en bleu)", "Sécurité Intégrale")
                    .text("introLead", "Texte d'introduction", "Dispositifs humains et cynophiles conformes aux standards stricts du CNAPS. De la surveillance de sites critiques à la gestion de foules événementielles, JB Sécurité garantit une maîtrise absolue des risques et des protocoles de dissuasion.")
                    .group("Bandeau supérieur")
                    .line("ribbonTitle", "Statut", "Dispositif Opérationnel Actif")
                    .line("ribbonText", "Mention", "Habilitation Préfectorale & CNAPS Art. L612-14 CSI")
                    .line("ribbonBadge", "Certifications", "Agents Certifiés CQP-APS / SSIAP / Cynophile")
                    .group("Encart Cellule Devis")
                    .line("quickLabel", "Intitulé", "Cellule Devis")
                    .line("quickPhone", "Téléphone", "09 80 26 55 90")
                    .line("quickText", "Texte", "Permanence technique & régulation opérationnelle 24/7")
                    .line("quickCta", "Bouton", "Demande d'Étude & Tarification")
                    .build(),
            section("Prestations", "Les 5 cartes de prestations : titres, descriptions et points forts")
                    .group("Carte 1 – Événementiel")
                    .line("p1Eyebrow", "Sur-titre", "Festivals, Salons, Soirées Privées")
                    .line("p1Title", "Titre", "Sécurité Événementielle & Gestion de Foule")
                    .text("p1Text", "Description", "Protection intégrale de vos rassemblements publics et privés. Nos équipes préviennent les mouvements de panique, régulent les jauges critiques et réalisent les filtrages conformément aux arrêtés préfectoraux.")
                    .line("p1Item1Title", "Point fort 1 – titre", "Filtrage & Palpation")
                    .text("p1Item1Text", "Point fort 1 – texte", "Inspection visuelle des bagages, détection de métaux et palpations sous contrôle d'OPJ habilité.")
                    .line("p1Item2Title", "Point fort 2 – titre", "Gestion des Incidents")
                    .text("p1Item2Text", "Point fort 2 – texte", "Isolement immédiat des perturbateurs, communication radio sécurisée UHF, coordination pompiers/SAMU.")
                    .line("p1Check1", "Engagement 1", "Badges CNAPS visibles & gilets d'identification")
                    .line("p1Check2", "Engagement 2", "Briefing tactique avant événement")
                    .line("p1BarLeft", "Légende photo (gauche)", "Dispositif Extérieur & Barriérage")
                    .line("p1BarRight", "Légende photo (droite)", "Maintien de l'Ordre Privé")
                    .group("Carte 2 – Gardiennage")
                    .line("p2Title", "Titre", "Gardiennage & Surveillance Fixe")
                    .text("p2Text", "Description", "Sécurisation permanente des sites sensibles : chantiers BTP, dépôts logistiques, usines industrielles et parcs tertiaires. Lutte active contre l'intrusion, les vols de matériaux et le vandalisme.")
                    .line("p2Item1Title", "Point fort 1 – titre", "Rondes de surveillance pointées")
                    .text("p2Item1Text", "Point fort 1 – texte", "Pointeaux NFC géolocalisés horodatés garantissant le respect exact des trajectoires de patrouille.")
                    .line("p2Item2Title", "Point fort 2 – titre", "Levée de doute & Télésurveillance")
                    .text("p2Item2Text", "Point fort 2 – texte", "Intervention sur déclenchement d'alarme 24/7 avec sécurisation immédiate des issues forcées.")
                    .line("p2Item3Title", "Point fort 3 – titre", "Sécurité Incendie SSIAP")
                    .text("p2Item3Text", "Point fort 3 – texte", "Vérification technique des organes de secours, plans d'évacuation ERP et conformité réglementaire.")
                    .line("p2Foot", "Pied de carte", "Postes fixes de jour & nuit")
                    .line("p2Link", "Lien", "Devis Site Fixe")
                    .group("Carte 3 – Cynophile")
                    .line("p3Title", "Titre", "Sécurité Cynophile (Maître-Chien)")
                    .text("p3Text", "Description", "Le binôme conducteur et chien constitue le moyen dissuasif le plus efficace pour la protection des vastes périmètres nocturnes, parkings isolés et zones à haut risque d'intrusion.")
                    .line("p3Item1Title", "Point fort 1 – titre", "Dissuasion Supérieure")
                    .text("p3Item1Text", "Point fort 1 – texte", "Capacité olfactive et auditive décuplée pour déceler des présences masquées dans l'obscurité totale.")
                    .line("p3Item2Title", "Point fort 2 – titre", "Carnet Vétérinaire à Jour")
                    .text("p3Item2Text", "Point fort 2 – texte", "Chiens vaccinés, assurés, déclarés au CNAPS et soumis à un entraînement continu.")
                    .line("p3Item3Title", "Point fort 3 – titre", "Cadre Légal Strict")
                    .text("p3Item3Text", "Point fort 3 – texte", "Muselière réglementaire, laisse d'intervention et respect de la légitime défense.")
                    .line("p3Foot", "Pied de carte", "Agrément Cynophile Spécifique")
                    .line("p3Link", "Lien", "Réserver un Binôme")
                    .group("Carte 4 – Nuit & Loisirs")
                    .line("p4Title", "Titre", "Filtrage, Nuit & Établissements de Loisirs")
                    .text("p4Text", "Description", "Gestion des files d'attente, contrôle des accréditations et sécurisation des établissements de nuit, discothèques, bars d'ambiance et salles polyvalentes.")
                    .line("p4Item1Title", "Point fort 1 – titre", "Vérification de Pièces & Billetterie")
                    .text("p4Item1Text", "Point fort 1 – texte", "Contrôle strict des titres d'accès, respect des jauges légales ERP de type P et N.")
                    .line("p4Item2Title", "Point fort 2 – titre", "Prévention des Conflits & Ébriété")
                    .text("p4Item2Text", "Point fort 2 – texte", "Désamorçage verbal calme et méthodique, refus d'accès aux personnes sous état d'ivresse manifeste.")
                    .line("p4Foot", "Pied de carte", "Service Nuit & Weekend")
                    .line("p4Link", "Lien", "Dispositif Nuit")
                    .group("Carte 5 – Accueil & Accréditations")
                    .line("p5Title", "Titre", "Accueil Sécurisé & Contrôle des Accréditations")
                    .text("p5Text", "Description", "Agents d'accueil-sécurité pour sièges d'entreprise, salons, inaugurations et réceptions privées. Vérification des invitations, remise des badges et filtrage courtois des accès.")
                    .line("p5Item1Title", "Point fort 1 – titre", "Listes d'Invités & Badges")
                    .text("p5Item1Text", "Point fort 1 – texte", "Pointage des listes nominatives, remise et contrôle des badges, gestion des zones à accès restreint.")
                    .line("p5Item2Title", "Point fort 2 – titre", "Présentation & Courtoisie")
                    .text("p5Item2Text", "Point fort 2 – texte", "Agents en tenue soignée, première image de votre événement, formés à l'accueil comme à la gestion des refus d'accès.")
                    .line("p5Foot", "Pied de carte", "Entreprises, Salons & Réceptions")
                    .line("p5Link", "Lien", "Devis Accueil Sécurisé")
                    .build(),
            section("Méthodologie en 4 étapes", "Protocole d'exécution, de l'audit à la restitution")
                    .line("methodPill", "Pastille", "Protocole d'Exécution Qualité")
                    .line("methodTitle", "Titre", "Méthodologie Opérationnelle en 4 Étapes")
                    .text("methodLead", "Introduction", "Chaque mission confiée à JB Sécurité respecte un processus rigoureux documenté de la phase préparatoire au débriefing.")
                    .group("Étape 01")
                    .line("step1Title", "Titre", "Audit & Diagnostic de Vulnérabilité")
                    .text("step1Text", "Texte", "Reconnaissance sur site, identification des accès sensibles, analyse des flux de personnes et calcul des effectifs d'agents réglementaires.")
                    .group("Étape 02")
                    .line("step2Title", "Titre", "Plan de Sécurisation & Consignes")
                    .text("step2Text", "Texte", "Rédaction des consignes de poste permanentes ou particulières, validation préfectorale préalable si requise et transmission au client.")
                    .group("Étape 03")
                    .line("step3Title", "Titre", "Déploiement & Contrôle PC 24/7")
                    .text("step3Text", "Texte", "Prise de poste avec contrôle d'émargement biométrique ou radio, supervision continue par notre chef de secteur et rondes inopinées.")
                    .group("Étape 04")
                    .line("step4Title", "Titre", "Main Courante & Restitution")
                    .text("step4Text", "Texte", "Rapports d'incident digitalisés transmis en temps réel, main courante électronique et compte-rendu mensuel d'activité opérationnelle.")
                    .build(),
            section("Habilitations & Urgence", "Matrice des habilitations et bloc « Mise en place immédiate »")
                    .group("Matrice des habilitations")
                    .line("habPill", "Pastille", "Spécifications & Conformité")
                    .line("habTitle", "Titre", "Matrice Technique des Habilitations")
                    .text("habNote", "Note", "Tous les agents disposent d'une carte professionnelle délivrée par le CNAPS en cours de validité.")
                    .group("Mise en place immédiate")
                    .line("urgentTitle", "Titre", "Besoin d'une Mise en Place Immédiate ?")
                    .text("urgentText", "Texte", "Sinistre, alarme répétée, intrusion en cours ou annulation de prestataire à quelques heures d'un événement : notre cellule de régulation active un dispositif de garde en urgence.")
                    .line("urgentLabel", "Intitulé de la ligne", "Ligne Directe Opérationnelle (24/7)")
                    .line("urgentPhone", "Téléphone", "07 86 74 77 59")
                    .line("urgentNote", "Précision", "Prise en compte immédiate par le superviseur de quart sans intermédiaire.")
                    .line("formTitle", "Titre du formulaire", "Demande d'Audit ou de Cotation Gratuite")
                    .line("formText", "Texte du formulaire", "Remplissez ce formulaire pour recevoir un devis chiffré sous 2 heures ouvrées.")
                    .build()
    ));

    public static final PageTextSchema EQUIPE = new PageTextSchema(EQUIPE_SLUG, "Notre Équipe",
            "/notre-equipe.html", "notre-equipe", List.of(
            section("Introduction & Indicateurs RH", "Accroche de la page et les 4 indicateurs RH")
                    .line("introTitle", "Titre H1 (début)", "Des Professionnels Engagés pour")
                    .line("introHighlight", "Titre H1 (milieu, en bleu)", "Votre Sécurité")
                    .line("introTitleEnd", "Titre H1 (fin)", "au Quotidien")
                    .line("introPill", "Pastille", "Ressources Humaines & Déontologie")
                    .text("introLead", "Texte d'introduction", "La sécurité n'est pas qu'une posture : c'est une rigueur de chaque seconde, une chaîne de commandement transparente et des femmes et des hommes formés aux plus hautes exigences légales et comportementales de la République.")
                    .group("Indicateurs RH")
                    .line("hrTitle", "Titre de l'encart", "Indicateurs RH")
                    .line("stat1Value", "Indicateur 1 – valeur", "100%")
                    .line("stat1Label", "Indicateur 1 – libellé", "Cartes CNAPS Valides")
                    .line("stat2Value", "Indicateur 2 – valeur", "0 min")
                    .line("stat2Label", "Indicateur 2 – libellé", "Défaut de Poste")
                    .line("stat3Value", "Indicateur 3 – valeur", "SST")
                    .line("stat3Label", "Indicateur 3 – libellé", "Secouristes Actifs")
                    .line("stat4Value", "Indicateur 4 – valeur", "24/7")
                    .line("stat4Label", "Indicateur 4 – libellé", "PC de Continuité")
                    .build(),
            section("Les 4 Fondamentaux", "Valeurs et éthique opérationnelle des effectifs")
                    .line("valuesEyebrow", "Sur-titre", "Éthique Opérationnelle")
                    .line("valuesTitle", "Titre", "Les 4 Fondamentaux de Nos Effectifs")
                    .text("valuesLead", "Introduction", "Chaque collaborateur JB Sécurité s'engage sous serment moral et contractuel à respecter la déontologie du Code de la Sécurité Intérieure.")
                    .group("Valeur 1")
                    .line("value1Title", "Titre", "Rigueur Déontologique")
                    .text("value1Text", "Texte", "Conformité CNAPS intégrale, port systématique du numéro de carte professionnelle, respect scrupuleux du cadre légal et contrôle d'honorabilité permanent.")
                    .line("value1Tag", "Étiquette", "Livre VI CSI Art. L612-20")
                    .group("Valeur 2")
                    .line("value2Title", "Titre", "Réactivité 24/7")
                    .text("value2Text", "Texte", "Mobilisation immédiate de renforts, permanence opérationnelle active jour et nuit, liaison directe avec le commandement et les forces régaliennes.")
                    .line("value2Tag", "Étiquette", "Disponibilité Continue")
                    .group("Valeur 3")
                    .line("value3Title", "Titre", "Sang-froid & Tempérance")
                    .text("value3Text", "Texte", "Désamorçage des conflits verbaux, maîtrise des gestes techniques de protection sans escalade, discernement absolu en milieu complexe ou sous tension.")
                    .line("value3Tag", "Étiquette", "Gestion des Tensions")
                    .group("Valeur 4")
                    .line("value4Title", "Titre", "Esprit de Corps")
                    .text("value4Text", "Texte", "Cohésion d'équipe infaillible, transmissions radio standardisées, solidarité de poste et soutien mutuel au service exclusif de la mission confiée.")
                    .line("value4Tag", "Étiquette", "Doctrine Commune")
                    .build(),
            section("Organigramme", "Direction opérationnelle et unités de terrain")
                    .line("orgEyebrow", "Sur-titre", "Structure Hiérarchique & Compétences")
                    .line("orgTitle", "Titre", "Organigramme de Vigilance Opérationnelle")
                    .text("orgLead", "Introduction", "Une chaîne de commandement fluide, lisible et traçable assurant l'exécution irréprochable des consignes particulières de chaque client.")
                    .group("Direction opérationnelle")
                    .line("cmdLabel", "Sur-titre", "Poste de Commandement & Contrôle")
                    .line("cmdTitle", "Titre", "Direction Opérationnelle & Contrôle Qualité")
                    .text("cmdText", "Texte", "Garant de la conformité réglementaire, de l'affectation des vacations et de la conduite des audits inopinés jour et nuit. Les superviseurs JB Sécurité vérifient en temps réel les mains courantes électroniques, l'état des dispositifs de rondes et la posture des agents sur site.")
                    .line("cmdMission1", "Mission clé 1", "Élaboration des consignes écrites de poste")
                    .line("cmdMission2", "Mission clé 2", "Audits de vigilance et tests d'intrusion")
                    .line("cmdMission3", "Mission clé 3", "Interface directe autorités & clients")
                    .line("cmdHab1", "Habilitation 1", "Titulaire Dirigeant d'Entreprise CNAPS")
                    .line("cmdHab2", "Habilitation 2", "SST & Sauveteur Secouriste du Travail")
                    .line("cmdHab3", "Habilitation 3", "Gestion de crise & évacuation ERP/IGH")
                    .line("cmdFoot1", "Mention 1", "Canal Radio crypté PC 24/7")
                    .line("cmdFoot2", "Mention 2", "Rapports d'incident digitalisés")
                    .group("Unité 1 – Gardiennage")
                    .line("unit1Label", "Sur-titre", "Unité Opérationnelle Polyvalente")
                    .line("unit1Title", "Titre", "Brigade de Gardiennage & Surveillance Chantier")
                    .text("unit1Text", "Texte", "Nos agents de surveillance humaine assurent le contrôle d'accès, le filtrage des entrées, la gestion des livraisons et la surveillance périphérique de sites industriels, tertiaires et zones logistiques.")
                    .line("unit1Check1", "Point 1", "Port de l'uniforme officiel complet avec écusson JB Sécurité visible")
                    .line("unit1Check2", "Point 2", "Ronde électronique pointée par balises NFC horodatées")
                    .line("unit1Check3", "Point 3", "Qualification APS (Agent de Prévention et de Sécurité) certifiée")
                    .group("Unité 2 – Événementiel")
                    .line("unit2Label", "Sur-titre", "Unité d'Intervention Nocturne & Festivals")
                    .line("unit2Title", "Titre", "Pôle Événementiel, Débit de Boissons & Concerts")
                    .text("unit2Text", "Texte", "Sécurisation des flux de public à haute densité, palpation de sécurité agréée, gestion de file d'attente et contrôle des accès backstage et loges.")
                    .line("unit2Check1", "Point 1", "Sens aigu de l'accueil, posture dissuasive mais mesurée")
                    .line("unit2Check2", "Point 2", "Agrément pour les palpations de sécurité et vérifications des sacs")
                    .line("unit2Check3", "Point 3", "Coordination étroite avec le SAMU et les forces de l'ordre locales")
                    .build(),
            section("Équipes en situation réelle", "Mosaïque photo : titres et légendes")
                    .line("mosaicEyebrow", "Sur-titre", "Visages du Terrain")
                    .line("mosaicTitle", "Titre", "Nos Équipes en Situation Réelle")
                    .text("mosaicLead", "Introduction", "Des agents identifiables, équipés et soudés, sur les événements comme sur les sites sensibles.")
                    .group("Légendes des photos")
                    .line("caption1", "Photo 1", "Agent en poste, oreillette radio")
                    .line("caption2", "Photo 2", "Présence rassurante en soirée")
                    .line("caption3", "Photo 3", "Effectifs déployés en ordre de marche")
                    .line("caption4", "Photo 4", "Équipe soudée en établissement")
                    .line("caption5", "Photo 5", "Binôme de surveillance nocturne")
                    .line("caption6", "Photo 6", "Inauguration & accueil du public")
                    .build(),
            section("Code de Déontologie", "Articles du CSI et obligations de traçabilité")
                    .line("deontoTitle", "Titre", "Code de Déontologie & Conformité CNAPS")
                    .text("deontoLead", "Introduction", "En application des articles R631-1 et suivants du Code de la Sécurité Intérieure, chaque agent JB Sécurité exerce ses fonctions sous strict contrôle étatique.")
                    .group("Article 1")
                    .line("art1Ref", "Référence", "Article R631-4 CSI")
                    .line("art1Title", "Titre", "Respect des Libertés Publiques")
                    .text("art1Text", "Texte", "Les agents de sécurité privée s'interdisent tout acte de nature à entraver l'exercice des libertés individuelles fondamentales et agissent avec une stricte neutralité politique et syndicale.")
                    .line("art1Note", "Note", "Vérification continue du casier judiciaire B2")
                    .group("Article 2")
                    .line("art2Ref", "Référence", "Article R631-10 CSI")
                    .line("art2Title", "Titre", "Tenue Réglementaire & Numéro d'Agrément")
                    .text("art2Text", "Texte", "L'uniforme comporte obligatoirement l'insigne d'entreprise distinctif et le numéro d'identification individuel de la carte professionnelle remis par le CNAPS.")
                    .line("art2Note", "Note", "Écusson brodé & brassard haute visibilité")
                    .group("Article 3")
                    .line("art3Ref", "Référence", "Article L612-14 CSI")
                    .line("art3Title", "Titre", "Mention Légale Obligatoire")
                    .text("art3Text", "Texte", "L'autorisation d'exercice ne confère aucune prérogative de puissance publique à l'entreprise ou aux personnes qui en bénéficient. Nos agents collaborent avec civisme avec la Police et la Gendarmerie nationale.")
                    .line("art3Note", "Note", "Agrément délivré sous l'autorité du Ministère de l'Intérieur")
                    .group("Bloc dépliable")
                    .line("accTitle", "Titre", "Obligations de Traçabilité Numérique & Cahier de Consignes")
                    .text("accText", "Texte", "Tous les événements de service (prises de poste, rondes, anomalies constatées, visites inopinées du superviseur) sont consignés sur un registre dématérialisé non modifiable, tenu à la disposition immédiate des agents de contrôle du CNAPS et des services de police lors des inspections.")
                    .build(),
            section("Recrutement", "Critères de candidature et formulaire express")
                    .line("jobsEyebrow", "Sur-titre", "Carrière & Recrutement")
                    .line("jobsTitle", "Titre", "Rejoindre les Effectifs de JB Sécurité")
                    .text("jobsLead", "Introduction", "Nous recrutons en continu des profils qualifiés, rigoureux et désireux de s'investir durablement au sein d'une structure attachée au respect des droits sociaux et de la sécurité des agents.")
                    .line("jobsCta", "Bouton", "Déposer une Candidature")
                    .group("Critère 1")
                    .line("crit1Title", "Titre", "Titres Obligatoires")
                    .text("crit1Text", "Texte", "Carte professionnelle CNAPS valide (Surveillance humaine ou Cynophile), attestation de formation CQP APS, casier judiciaire compatible avec l'exercice de la profession.")
                    .group("Critère 2")
                    .line("crit2Title", "Titre", "Qualifications Médicales & Secours")
                    .text("crit2Text", "Texte", "Certificat SST (Sauveteur Secouriste du Travail) à jour du recyclage MAC, aptitude physique délivrée par la médecine du travail, certificat cynotechnique pour conducteurs de chiens.")
                    .group("Critère 3")
                    .line("crit3Title", "Titre", "Posture & Déontologie")
                    .text("crit3Text", "Texte", "Excellente élocution en français, présentation soignée, ponctualité exemplaire, capacité de rédaction de mains courantes claires et maîtrise des techniques de désescalade verbale.")
                    .group("Formulaire candidat")
                    .line("formLabel", "Sur-titre", "Formulaire Express Candidat")
                    .line("formTitle", "Titre", "Transmettez Votre Dossier RH")
                    .text("formText", "Texte", "Remplissez ce formulaire pour planifier un entretien avec notre direction opérationnelle à Amiens.")
                    .build()
    ));

    public static final PageTextSchema CONTACT = new PageTextSchema(CONTACT_SLUG, "Devis & Contact",
            "/devis-contact.html", "devis-contact", List.of(
            section("Introduction & Bandeau", "Accroche de la page et bandeau du poste central")
                    .line("introTitle", "Titre H1 (début)", "Demande de Devis Personnalisé")
                    .line("introHighlight", "Titre H1 (fin, en bleu)", "& Contact Rapide")
                    .text("introLead", "Texte d'introduction", "Sécurisation de sites sensibles, gardiennage d'infrastructures ou filtrage événementiel. Évaluation technique immédiate avec engagement de réponse garantie sous 2h ouvrées.")
                    .group("Bandeau supérieur")
                    .line("ribbonStatus", "Statut", "Poste Central Opérationnel")
                    .line("ribbonText", "Mention", "Dispositif de sécurité conforme Art. L612-14 du CSI")
                    .line("ribbonCnaps", "Agrément affiché", "CNAPS AUT-080-2123-10-29-20240955140")
                    .build(),
            section("Coordonnées & Garanties", "Numéros, courriel et adresse repris sur toute la page")
                    .line("urgentPhone", "Téléphone d'urgence 24/7", "07 86 74 77 59")
                    .line("standardPhone", "Ligne standard", "09 80 26 55 90")
                    .line("whatsappPhone", "WhatsApp", "07 86 74 77 59")
                    .line("email", "Courriel professionnel", "contact@jbsecurite.fr")
                    .line("address", "Base opérationnelle (adresse)", "53 avenue de l'Europe, Bureau 4 bis, 80080 Amiens")
                    .group("Garanties & Conformité")
                    .line("guaranteesTitle", "Titre", "Garanties & Conformité")
                    .line("guarantee1", "Garantie 1", "Agrément CNAPS N° AUT-080-2123-10-29-20240955140")
                    .line("guarantee2", "Garantie 2", "Cartes Professionnelles CQP/APS à jour")
                    .line("guarantee3", "Garantie 3", "Assurance RC Pro Sécurité Privée")
                    .line("guarantee4", "Garantie 4", "Devis gratuit sous 2h et sans engagement")
                    .build(),
            section("Zone d'intervention", "Rayonnement territorial autour d'Amiens")
                    .line("zoneEyebrow", "Sur-titre", "Rayonnement Territorial")
                    .line("zoneTitle", "Titre", "Zone d'Intervention Rapide")
                    .text("zoneLead", "Introduction", "Depuis notre siège opérationnel basé à Amiens, nos patrouilles et équipes d'astreinte rayonnent sur l'ensemble des Hauts-de-France et assurent des missions régulières en Île-de-France.")
                    .line("zoneLegendTitle", "Légende – titre", "Rayon d'action immédiat")
                    .text("zoneLegendText", "Légende – villes", "Amiens, Beauvais, Compiègne, Abbeville, Saint-Quentin, Arras, Lille, Roissy-CDG et première couronne parisienne.")
                    .group("Encart photo")
                    .line("zonePhotoCaption", "Légende de la photo", "Agents JB Sécurité en poste filtrage & surveillance")
                    .text("zoneSideText", "Texte", "Nos agents sont équipés de tenues réglementaires homologuées, de systèmes de communication sécurisés et de matériels de ronde avec rapports informatisés.")
                    .line("zoneCta", "Bouton", "Mobiliser une patrouille maintenant")
                    .build(),
            section("Questions fréquentes", "Les 4 questions / réponses de la FAQ")
                    .line("faqEyebrow", "Sur-titre", "Questions Fréquentes & Cadre Légal")
                    .line("faqTitle", "Titre", "Tout Savoir sur nos Prestations")
                    .text("faqLead", "Introduction", "La sécurité privée est soumise à une réglementation rigoureuse du Code de la Sécurité Intérieure (CSI). Voici les réponses transparentes à vos interrogations opérationnelles.")
                    .group("Question 1")
                    .line("faq1Tag", "Thème", "Délai d'intervention")
                    .line("faq1Question", "Question", "En combien de temps pouvez-vous déployer des agents ?")
                    .text("faq1Answer", "Réponse", "Pour les situations d'urgence (effraction, panne de système d'alarme, sinistre, alerte intrusion), notre service d'astreinte est capable de positionner un agent ou un binôme cynophile en moins de 2 heures sur la zone d'Amiens et ses environs. Pour les événements planifiés, nous recommandons une notification sous 48 à 72 heures.")
                    .group("Question 2")
                    .line("faq2Tag", "Thème", "Réglementation CNAPS")
                    .line("faq2Question", "Question", "Vos agents disposent-ils tous d'un agrément officiel ?")
                    .text("faq2Answer", "Réponse", "Absolument. Chaque intervenant JB Sécurité détient obligatoirement une carte professionnelle délivrée par le CNAPS en cours de validité (CQP-APS, Agent Cynophile, ou diplôme SSIAP pour la sécurité incendie). Nous tenons nos registres et numéros d'agrément à disposition de vos services de contrôle.")
                    .group("Question 3")
                    .line("faq3Tag", "Thème", "Tarification & Devis")
                    .line("faq3Question", "Question", "Comment est calculé le tarif horaire d'une prestation ?")
                    .text("faq3Answer", "Réponse", "Nos devis sont strictement transparents et conformes à la convention collective nationale des entreprises de prévention et de sécurité. Le coût dépend de la qualification requise (agent de surveillance, maître-chien, chef d'équipe), des horaires (jour, nuit, dimanche, jours fériés) et de la durée de l'engagement.")
                    .group("Question 4")
                    .line("faq4Tag", "Thème", "Discrétion & Confidentialité")
                    .line("faq4Question", "Question", "Quelles garanties de confidentialité offrez-vous ?")
                    .text("faq4Answer", "Réponse", "Tous nos contrats intègrent une clause de confidentialité stricte. Les plans de vos locaux, codes d'accès, rapports de main courante et protocoles internes demeurent strictement confidentiels et sont archivés conformément au RGPD.")
                    .build(),
            section("Appel direct", "Bandeau final « Besoin d'un déploiement dans l'heure ? »")
                    .line("ctaKicker", "Sur-titre", "Besoin d'un déploiement dans l'heure ?")
                    .line("ctaTitle", "Titre", "Ne perdez pas de temps avec un formulaire.")
                    .text("ctaText", "Texte", "Contactez immédiatement le poste de coordination opérationnelle pour une sécurisation sans délai de votre périmètre.")
                    .build()
    ));

    /**
     * Informations légales et réseaux sociaux : affichées dans les Mentions légales
     * et dans le pied de page de toutes les pages publiques.
     */
    public static final PageTextSchema INFOS = new PageTextSchema(INFOS_SLUG, "Infos légales & Réseaux",
            "/mentions-legales.html", "mentions-legales", List.of(
            section("Identité de l'entreprise", "Repris dans les Mentions légales et dans la ligne légale du pied de page")
                    .line("companyName", "Nom de l'entreprise", "JB Sécurité")
                    .line("legalForm", "Forme juridique (en toutes lettres)", "Société par Actions Simplifiée Unipersonnelle (SASU)")
                    .line("legalFormShort", "Forme juridique (abrégée, pied de page)", "SASU")
                    .line("capital", "Capital social", "1 000 euros")
                    .line("headOffice", "Siège social", "53 avenue de l'Europe, Bureau 4 bis, 80080 Amiens")
                    .line("siren", "SIREN", "931 108 823")
                    .line("siret", "SIRET", "931 108 823 00028")
                    .line("rcs", "Immatriculation R.C.S.", "R.C.S. d'Amiens 931 108 823")
                    .line("authorization", "Autorisation d'exercer (CNAPS)", "AUT-080-2123-10-29-20240955140")
                    .line("director", "Directeur de la publication", "[nom du dirigeant à compléter]")
                    .line("host", "Hébergeur (nom, adresse, téléphone)", "[nom, adresse et téléphone de l'hébergeur à compléter]")
                    .build(),
            section("Réseaux sociaux", "Icônes du pied de page (adresses complètes commençant par https://)")
                    .line("instagramUrl", "Lien Instagram", "https://www.instagram.com/jb_securite/")
                    .line("facebookUrl", "Lien Facebook", "https://www.facebook.com/people/JB-Secu/61579480097419/")
                    .build()
    ));

    public static final List<PageTextSchema> ALL = List.of(PRESTATIONS, EQUIPE, CONTACT, INFOS);

    private PageTextSchemas() {
    }

    public static Optional<PageTextSchema> find(String slug) {
        return ALL.stream().filter(schema -> schema.slug().equals(slug)).findFirst();
    }

    private static SectionBuilder section(String title, String subtitle) {
        return new SectionBuilder(title, subtitle);
    }

    private static final class SectionBuilder {
        private final String title;
        private final String subtitle;
        private final List<PageTextSchema.Field> fields = new ArrayList<>();
        private String pendingGroup;

        private SectionBuilder(String title, String subtitle) {
            this.title = title;
            this.subtitle = subtitle;
        }

        SectionBuilder group(String group) {
            this.pendingGroup = group;
            return this;
        }

        SectionBuilder line(String key, String label, String defaultValue) {
            return add(key, label, defaultValue, false, LINE);
        }

        SectionBuilder text(String key, String label, String defaultValue) {
            return add(key, label, defaultValue, true, TEXT);
        }

        private SectionBuilder add(String key, String label, String defaultValue, boolean multiline, int maxLength) {
            fields.add(new PageTextSchema.Field(key, label, pendingGroup, defaultValue, multiline, maxLength));
            pendingGroup = null;
            return this;
        }

        PageTextSchema.Section build() {
            return new PageTextSchema.Section(title, subtitle, List.copyOf(fields));
        }
    }
}
