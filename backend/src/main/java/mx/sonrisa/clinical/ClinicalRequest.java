package mx.sonrisa.clinical;

public record ClinicalRequest(String allergies,String medicalConditions,String medications,String medicalNotes,
    String previousTreatments,String hygieneHabits,String dentalNotes) {}
