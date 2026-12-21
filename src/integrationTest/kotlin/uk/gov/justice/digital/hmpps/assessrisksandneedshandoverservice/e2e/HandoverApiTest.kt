package uk.gov.justice.digital.hmpps.arnsassessmentplatformapi.e2e.v2

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.expectBody
import uk.gov.justice.digital.hmpps.arnsassessmentplatformapi.e2e.IntegrationTestBase
import uk.gov.justice.digital.hmpps.assessrisksandneedshandoverservice.e2e.oasys.OasysHelper
import uk.gov.justice.digital.hmpps.hmppsassessrisksandneedshandoverservice.context.entity.Accommodation
import uk.gov.justice.digital.hmpps.hmppsassessrisksandneedshandoverservice.context.entity.AlcoholMisuse
import uk.gov.justice.digital.hmpps.hmppsassessrisksandneedshandoverservice.context.entity.CriminogenicNeedsData
import uk.gov.justice.digital.hmpps.hmppsassessrisksandneedshandoverservice.context.entity.DrugMisuse
import uk.gov.justice.digital.hmpps.hmppsassessrisksandneedshandoverservice.context.entity.EducationTrainingEmployability
import uk.gov.justice.digital.hmpps.hmppsassessrisksandneedshandoverservice.context.entity.HandoverPrincipal
import uk.gov.justice.digital.hmpps.hmppsassessrisksandneedshandoverservice.context.entity.Location
import uk.gov.justice.digital.hmpps.hmppsassessrisksandneedshandoverservice.context.entity.PersonalRelationshipsAndCommunity
import uk.gov.justice.digital.hmpps.hmppsassessrisksandneedshandoverservice.context.entity.SubjectDetails
import uk.gov.justice.digital.hmpps.hmppsassessrisksandneedshandoverservice.context.entity.ThinkingBehaviourAndAttitudes
import uk.gov.justice.digital.hmpps.hmppsassessrisksandneedshandoverservice.context.entity.UserAccess
import uk.gov.justice.digital.hmpps.hmppsassessrisksandneedshandoverservice.handover.request.CreateHandoverLinkRequest
import uk.gov.justice.digital.hmpps.hmppsassessrisksandneedshandoverservice.handover.response.CreateHandoverLinkResponse
import java.time.LocalDate
import kotlin.properties.Delegates
import kotlin.random.Random

@DisplayName("Handover API Tests")
class HandoverApiTest : IntegrationTestBase() {

  private var sentencePlanVersion by Delegates.notNull<Long>()
  private var assessmentVersion by Delegates.notNull<Long>()

  val crn = Random.nextInt(0, 100000).toString().padStart(5, '0')
  val oasysPk = Random.nextInt(0, 1_000_000_000).toString()

  val criminogenicNeedsData = CriminogenicNeedsData(
    accommodation = Accommodation(
      accLinkedToHarm = "YES",
      accLinkedToReoffending = "YES",
      accStrengths = "NO",
      accOtherWeightedScore = "4",
    ),
    educationTrainingEmployability = EducationTrainingEmployability(
      eteLinkedToHarm = "NO",
      eteLinkedToReoffending = "YES",
      eteStrengths = "NO",
      eteOtherWeightedScore = "4",
    ),
    drugMisuse = DrugMisuse(
      drugLinkedToHarm = "YES",
      drugLinkedToReoffending = "YES",
      drugStrengths = "NO",
      drugOtherWeightedScore = "3",
    ),
    alcoholMisuse = AlcoholMisuse(
      alcoholLinkedToHarm = "YES",
      alcoholLinkedToReoffending = "NO",
      alcoholStrengths = "NO",
      alcoholOtherWeightedScore = "3",
    ),
    personalRelationshipsAndCommunity = PersonalRelationshipsAndCommunity(
      relLinkedToHarm = "NO",
      relLinkedToReoffending = "NO",
      relStrengths = "YES",
      relOtherWeightedScore = "0",
    ),
    thinkingBehaviourAndAttitudes = ThinkingBehaviourAndAttitudes(
      thinkLinkedToHarm = "YES",
      thinkLinkedToReoffending = "YES",
      thinkStrengths = "NO",
      thinkOtherWeightedScore = "4",
    ),
  )

  val subjectDetails = SubjectDetails(
    crn = crn,
    pnc = "UNKNOWN",
    givenName = "INTEGRATIONS",
    familyName = "PLAYWRIGHT",
    dateOfBirth = LocalDate.of(1988, 1, 1),
    gender = 1,
    location = Location.COMMUNITY,
    nomisId = "A1234BC",
    sexuallyMotivatedOffenceHistory = "YES",
  )

  fun generatedUserid(prefix: String = "int-test"): String {
    val timestamp = System.currentTimeMillis()
    val userId = Random.nextInt(1000).toString().padStart(4, '0')
    return "$prefix-$timestamp-$userId"
  }

  @BeforeAll
  fun beforeAll() {
    val createOasysResponse = OasysHelper.create(coordinatorTestClient, crn, oasysPk)

    assertThat(createOasysResponse?.sentencePlanVersion).isNotNull
    assertThat(createOasysResponse?.sanAssessmentVersion).isNotNull

    sentencePlanVersion = createOasysResponse?.sentencePlanVersion!!
    assessmentVersion = createOasysResponse.sanAssessmentVersion
  }

  @Test
  fun `get Handover link`() {
    val createHandoverLinkRequest = CreateHandoverLinkRequest(
      user = HandoverPrincipal(
        identifier = generatedUserid(),
        displayName = "Test User",
        accessMode = UserAccess.READ_WRITE,
        returnUrl = System.getenv("OASYS_RETURN_URL"),
      ),
      subjectDetails = subjectDetails,
      oasysAssessmentPk = oasysPk,
      assessmentVersion = assessmentVersion,
      sentencePlanVersion = sentencePlanVersion,
      criminogenicNeedsData = criminogenicNeedsData,
    )

    val handoverResponse = webTestClient.post().uri("/handover")
      .bodyValue(createHandoverLinkRequest)
      .accept(MediaType.APPLICATION_JSON)
      .exchange()
      .expectStatus().isOk
      .expectBody<CreateHandoverLinkResponse>()
      .returnResult().responseBody

    assertThat(handoverResponse).isNotNull
    assertThat(handoverResponse?.handoverLink).contains("/handover/")
  }

  @Test
  fun `get modsec not acceptable`() {
    val errorResponse = webTestClient.post().uri("?q=<script>>alert(1)</script>")
      .accept(MediaType.APPLICATION_JSON)
      .exchange()
      .expectStatus().isEqualTo(406)
      .expectBody<String>()
      .returnResult().responseBody

    assertThat(errorResponse).contains("Not Acceptable")
  }
}
