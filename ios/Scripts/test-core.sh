#!/usr/bin/env bash
# Portable Foundation-only checks on Linux. For Apple SDK tests use test-apple.sh.
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf -- "$tmp"' EXIT
compiler="${SWIFTC:-swiftc}"
swiftc -frontend -parse -swift-version 5 Handwriting/*.swift Handwriting/*/*.swift HandwritingTests/*.swift HandwritingUITests/*.swift
"$compiler" -swift-version 5 -emit-library -emit-module -enable-testing -module-name Handwriting \
    -emit-module-path "$tmp/Handwriting.swiftmodule" -o "$tmp/libHandwriting.so" \
    Handwriting/Core/*.swift Handwriting/Profiles/{ProfileData,InkMask,NoteStrip}.swift \
    Handwriting/Rendering/{InkDesign,InkLayout,InkFormula}.swift Handwriting/Homework/HomeworkS*.swift
cp Handwriting/Resources/HandTraces.json "$tmp/"
cat > "$tmp/main.swift" <<'SWIFT'
import XCTest
XCTMain([
    testCase([
        ("testWorksheetOnlySendsSelection", asyncTest(AccountTests.testWorksheetOnlySendsSelection)),
        ("testSingleExerciseReview", asyncTest(AccountTests.testSingleExerciseReview)),
        ("testPasswordAndAddress", AccountTests.testPasswordAndAddress),
        ("testConfigurationAndCallback", AccountTests.testConfigurationAndCallback),
        ("testOnlyVerifiedIdentity", AccountTests.testOnlyVerifiedIdentity),
        ("testRegistrationAndResend", asyncTest(AccountTests.testRegistrationAndResend)),
        ("testInterruptedVerification", asyncTest(AccountTests.testInterruptedVerification)),
        ("testRecoveryNeverRotates", asyncTest(AccountTests.testRecoveryNeverRotates)),
        ("testStoredSessionCannotUnlockOffline", asyncTest(AccountTests.testStoredSessionCannotUnlockOffline)),
        ("testAccessExpiresWithoutAnotherRequest", asyncTest(AccountTests.testAccessExpiresWithoutAnotherRequest)),
        ("testDeniedUserCheckLocksStudio", asyncTest(AccountTests.testDeniedUserCheckLocksStudio)),
        ("testRecoveryCannotOpenStudio", asyncTest(AccountTests.testRecoveryCannotOpenStudio)),
        ("testLogoutPermanentlyClosesOldLibraryAndExports", asyncTest(AccountTests.testLogoutPermanentlyClosesOldLibraryAndExports)),
        ("testDeletedAccountClosesStudio", asyncTest(AccountTests.testDeletedAccountClosesStudio)),
        ("testRotationAndOfflineLogout", asyncTest(AccountTests.testRotationAndOfflineLogout)),
        ("testWrongIdentityCannotDelete", asyncTest(AccountTests.testWrongIdentityCannotDelete)),
        ("testStorageFailureDoesNotPublishSession", asyncTest(AccountTests.testStorageFailureDoesNotPublishSession)),
        ("testNoSessionOnAutomaticConfirmation", asyncTest(AccountTests.testNoSessionOnAutomaticConfirmation))
    ]),
    testCase([
        ("profileImport", ProfileTests.testPortableProfileKeepsDotsAndLocalIdentity),
        ("malformed", ProfileTests.testMalformedTracesAreRejected),
        ("mathCoverage", ProfileTests.testMathCoverageAndReplacingEstimates),
        ("setupDestination", ProfileTests.testSetupResumesOnlyAnExplicitPDFTaskAfterEnoughLetters),
        ("noise", ProfileTests.testNoiseAndEdgeDetection),
        ("dots", ProfileTests.testDistantDotsDoNotShrinkOrLiftBody),
        ("crop", ProfileTests.testCropKeepsWordAndRequiresOptInForIndividualLetters)
    ]),
    testCase([
        ("coverage", RenderingTests.testMathCoverageAndPersonalWords),
        ("fineNib", RenderingTests.testFineNibDoesNotChangeBaselineOrLetterBody),
        ("motion", RenderingTests.testStableMotionAndPersonalVariants),
        ("formulas", RenderingTests.testDisplayFormulaGrammar)
    ]),
    testCase([
        ("example", HomeworkTests.testReleaseExample),
        ("arithmetic", HomeworkTests.testLabelsArithmeticAndWordProblems),
        ("conflicts", HomeworkTests.testConflictsStayOpenUntilExplicitCorrection),
        ("formattedOutput", HomeworkTests.testRendererReceivesOnlyLocallyFormattedMathAndTables),
        ("structured", HomeworkTests.testStructuredCalculations),
        ("subjects", HomeworkTests.testSubjectExamples),
        ("limits", HomeworkTests.testLimitsAndAmbiguity)
    ]),
    testCase([
        ("testSnapshotsContainOnlyChosenInk", asyncTest(InkVaultTests.testSnapshotsContainOnlyChosenInk)),
        ("testRejectedAndIncompleteOperations", asyncTest(InkVaultTests.testRejectedAndIncompleteOperations)),
        ("testLogoutDuringDownloadAndStaleUpload", asyncTest(InkVaultTests.testLogoutDuringDownloadAndStaleUpload)),
        ("invalidSnapshot", InkVaultTests.testInvalidMeasurementsAndUnsupportedSnapshots),
        ("flowV1", InkVaultTests.testSharedFlowContract),
        ("reviewProfile", InkVaultTests.testReviewProfileCanBeUsedAfterTransfer)
    ]),
    testCase([
        ("testPersonalLibrariesAreIsolated", asyncTest(LibraryTests.testPersonalLibrariesAreIsolated)),
        ("testLegacyAdoptionRequiresConsentAndOneOwner", asyncTest(LibraryTests.testLegacyAdoptionRequiresConsentAndOneOwner)),
        ("testInterruptedAdoptionCanResumeForSameAccount", asyncTest(LibraryTests.testInterruptedAdoptionCanResumeForSameAccount)),
        ("testLegacyAdoptionPreservesCurrentLibrary", asyncTest(LibraryTests.testLegacyAdoptionPreservesCurrentLibrary)),
        ("testSignedOutCannotAdoptLegacy", asyncTest(LibraryTests.testSignedOutCannotAdoptLegacy)),
        ("reopen", asyncTest(LibraryTests.testReopenDuplicateAndDeleteIndependently)),
        ("integrity", asyncTest(LibraryTests.testInvalidWritesPreserveStateAndDamagedIndexIsNeverReplaced)),
        ("order", LibraryTests.testOrderingAndSearch),
        ("solution", asyncTest(LibraryTests.testSolutionFlowsThroughPersonalInkAndReopens))
    ])
])
SWIFT
"$compiler" -swift-version 5 -I "$tmp" -L "$tmp" -lHandwriting -Xlinker -rpath -Xlinker "$tmp" \
  HandwritingTests/*.swift "$tmp/main.swift" -o "$tmp/CoreTests"
"$tmp/CoreTests"
