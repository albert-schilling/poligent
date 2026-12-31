package de.poligent.assessment.relevance

import de.poligent.legislation.Profile
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
class RelevanceAssessmentController(private val service: RelevanceAssessmentService) {
    // POST, so the Profile and the question stay out of URLs and access logs.
    @PostMapping("/api/assessments")
    fun assess(@RequestBody request: AssessmentRequest) =
        service.assess(request.question, request.profile)
}

data class AssessmentRequest(val question: String, val profile: Profile)
