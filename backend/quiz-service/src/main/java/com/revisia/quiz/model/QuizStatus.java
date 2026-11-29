package com.revisia.quiz.model;

/**
 * Cycle de vie d'un quiz. Principe : "l'IA propose, l'enseignant décide".
 * Seuls les quiz PUBLISHED sont visibles par les étudiants.
 */
public enum QuizStatus {
    GENERATING, // l'IA travaille en arrière-plan
    DRAFT,      // brouillon prêt, en attente de relecture par l'enseignant
    PUBLISHED,  // validé et publié par l'enseignant
    FAILED      // la génération a échoué
}
