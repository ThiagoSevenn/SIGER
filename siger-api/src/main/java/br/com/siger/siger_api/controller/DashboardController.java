package br.com.siger.siger_api.controller;

import br.com.siger.siger_api.dto.meeting.MeetingDayAndTimeDTO;
import br.com.siger.siger_api.dto.meeting.MeetingParticipationResponseDTO;
import br.com.siger.siger_api.enums.EnumParticipantParticipation;
import br.com.siger.siger_api.enums.EnumUserType;
import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.model.Participant;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.service.MeetingService;
import br.com.siger.siger_api.service.ParticipantService;
import br.com.siger.siger_api.service.UserService;
import br.com.siger.siger_api.utils.SecurityUtils;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Dashboard")
@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    @Autowired
    MeetingService meetingService;
    @Autowired
    UserService userService;
    @Autowired
    ParticipantService participantService;

    @GetMapping("/attendance/meeting/general")
    public ResponseEntity<Double> generalAttendanceFee(){
        List<Meeting> list = (List<Meeting>) meetingService.findAll();

        double presents = 0, total = 0;
        for(Meeting meeting : list){
            for(Participant participant : meeting.getParticipants()){
                total++;
                if (participant.getParticipation() == EnumParticipantParticipation.PARTICIPOU){
                    presents++;
                }
            }
        }

        double attendance = (presents/total) * 100;
        return ResponseEntity.ok(attendance);
    }

    @GetMapping("/attendance/meeting/me")
    public ResponseEntity<Double> attendanceUser(){
        User user = SecurityUtils.currentUser();
        List<MeetingParticipationResponseDTO> response;

        if (user.getType() == EnumUserType.ADMIN) {
            response = meetingService.findAll()
                    .stream()
                    .map(meeting ->
                            MeetingParticipationResponseDTO.fromEntity(
                                    meeting,
                                    null
                            )
                    )
                    .toList();
        } else {
            response = meetingService.findAllByUserId(user.getId());
        }

        double presents = 0, total = 0;
        for (MeetingParticipationResponseDTO meetingParticipationResponseDTO : response) {
            Meeting meeting = meetingParticipationResponseDTO.toEntity();
            Participant participant = participantService.findByUserIdAndMeetingId(user.getId(), meeting.getId());
            total++;
            if (participant != null && participant.getParticipation() == EnumParticipantParticipation.PARTICIPOU) {
                presents++;
            }

        }

        double attendance = (presents/total) * 100;
        return ResponseEntity.ok(attendance);
    }

    @GetMapping("/attendance/meeting/{id:[0-9]+}")
    public ResponseEntity<Double> individualAttendanceFee(@PathVariable Long meetingId){
        Meeting meeting = meetingService.findById(meetingId);

        double presents = 0, total = meeting.getParticipants().size();

        for(Participant participant : meeting.getParticipants()){
            if (participant.getParticipation() == EnumParticipantParticipation.PARTICIPOU){
                presents++;
            }
        }

        double attendance = (presents/total) * 100;
        return ResponseEntity.ok(attendance);
    }

    @GetMapping("/average-time")
    public ResponseEntity<Double> averageTime(){
        List<Meeting> list = (List<Meeting>) meetingService.findAll();

        double minutes = 0;
        for(Meeting meeting : list){
            minutes += meeting.getDuration();
        }

        double avarage = minutes / list.size();
        return ResponseEntity.ok(avarage);
    }

    @GetMapping("/average-time/me")
    public ResponseEntity<Double> averageTimeUser(){
        User user = SecurityUtils.currentUser();
        List<MeetingParticipationResponseDTO> response;

        if (user.getType() == EnumUserType.ADMIN) {
            response = meetingService.findAll()
                    .stream()
                    .map(meeting ->
                            MeetingParticipationResponseDTO.fromEntity(
                                    meeting,
                                    null
                            )
                    )
                    .toList();
        } else {
            response = meetingService.findAllByUserId(user.getId());
        }

        double minutes = 0;
        for(MeetingParticipationResponseDTO meeting : response){
            minutes += meeting.duration();
        }

        double avarage = minutes / response.size();
        return ResponseEntity.ok(avarage);
    }

    @GetMapping("/all-attendance-times")
    public ResponseEntity<List<MeetingDayAndTimeDTO>> allAttendance(){
        return ResponseEntity.ok(meetingService.findAllParticipatedMeetingsTimesByAuthenticatedUser());
    }

    @GetMapping("/higher-attendance")
    public ResponseEntity<MeetingDayAndTimeDTO> higherAttendance(){
        return ResponseEntity.ok(meetingService.findHigherAttendenceTime());
    }
}
