package com.puzzlix.solid_task.domain.issue;

import com.puzzlix.solid_task.domain.issue.dto.IssueRequest;
import com.puzzlix.solid_task.domain.issue.event.IssueStatusChangedEvent;
import com.puzzlix.solid_task.domain.project.Project;
import com.puzzlix.solid_task.domain.project.ProjectRepository;
import com.puzzlix.solid_task.domain.user.Role;
import com.puzzlix.solid_task.domain.user.User;
import com.puzzlix.solid_task.domain.user.UserRepository;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.AccessDeniedException;
import java.util.List;
import java.util.NoSuchElementException;

@Service // IOC
@RequiredArgsConstructor
@Transactional
public class IssueService {

    // 구체 클래스가 아닌, IssueRepository 라는 역할(인터페이스)에만 의존한다
    private final IssueRepository issueRepository;
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    // 이벤트 발행자(스프링이 제공)
    // 이 객체를 통해서 애플리케이션의 다른 부분에 "어떤 이벤트가 발생 했다" 라는 것을 알릴 수 있다.
    private final ApplicationEventPublisher eventPublisher;

    public Issue updateIssueStatus(Long issueId, IssueStatus status,String requestUserEmail,Role userRole){
        Issue issue = issueRepository.findById(issueId).orElseThrow(() -> new NoSuchElementException("해당 ID의 이슈를 찾을 수 없습니다."));
        //관리자가 아니거나 담당자가 아니면 상태를 변경 못함.
        if(userRole != Role.ADMIN && issue.getAssignee().getEmail().equals(requestUserEmail)){
            throw new SecurityException("이슈 살태를 변경할 권한이 없습니다.");
        }

        issue.setIssueStatus(status);

        if(status ==  IssueStatus.DONE){
            // 이벤트 발생 (방송)
            eventPublisher.publishEvent(new IssueStatusChangedEvent(issue));
        }
        return issue;
    }
    //수정 기능 중에 Update <--/ 이슈 id
    // 1. 이슈 존재 여부 확인 -- SELECT
    // 2.
    // 3.
    // 4. JPA 사용 (수정 전략) ---> dirty checking
    public Issue updateIssue(Long issueId, IssueRequest.Update request,String requestUserEmail ){
        User requestUser = userRepository.findByEmail(requestUserEmail)
                .orElseThrow(()->new NoSuchElementException("요청한 사용자를 찰을 수 없습니다."));
        Issue issue = issueRepository.findById(issueId).
                orElseThrow(()->new NoSuchElementException("해당 아이디에 이슈를 찾을 수 없습니다."));

        //인가 처리 -> 관리자라면 수정 가능하게 변경
        // 인가 처리 -> 관리자라면 수정 가능하게 변경
        boolean isAdmin = requestUser.getRole() == Role.ADMIN;
        boolean isReporter = requestUser.getId().equals(issue.getReporter().getId());

        // 관리자도 아니고, 작성자도 아니면 예외 발생
        if(!isAdmin && !isReporter) {
            throw new SecurityException("이슈를 수정할 권한이 없습니다.");
        }


        //넘어온 값이 담당자 할당 여부에 따로 분기 처기 되어야함
        if(request.getAssigneeId() != null){
            User assignee = userRepository.findById(request.getAssigneeId()).
                    orElseThrow(()->new NoSuchElementException("해당 ID에 담당자를 찾을 수 없습니다."));
            //담당자 할당
            issue.setAssignee(assignee);
        }

        issue.setTitle(request.getTitle());
        issue.setDescription(request.getDescription());

        //JPA 변경 감지(Dirty Checking) 덕분에 save() 명시적으로 호출 하지 않아도
        //트랜잭션이 끝날 때 변경된 내용이 DB에 자동으로 반영 된다.

        return  issue;
    }

    //인가처리해주세요 -ADMIN 만가능
    //지금 접근한 유저 정보가 필요하다.
    public void deleteIssue(Long issueId, String requestUserEmail, Role userRole){
        //if(!issueRepository.existsById(issueId)){
        //    throw new NoSuchElementException("해당 ID의 이슈를 찾을 수 없습니다.");
        //}
        Issue issue = issueRepository.findById(issueId).orElseThrow(()-> new NoSuchElementException("해당 ID의 이슈를 찾을 수 없습니다."));

        if(userRole != Role.ADMIN && !issue.getReporter().getEmail().equals(requestUserEmail)){
            throw new SecurityException("삭제 할 권한이 없습니다.");
        }

        //1. 이메일로 사용자 조회
        //2. 사용자의 ROLL을 확인해서 AMMIN인 경우 삭제가능
        //3. 추가 로직- 보고자도 삭제할수 있는기능 추가 (실수로 등록시)
        issueRepository.deleteById(issueId);
    }




    // 이슈 생성 로직
    public Issue createIssue(IssueRequest.Create request) {
        // 보고자 ID -> 실제 회원이 있는가?
        User reporter = userRepository.findById(request.getReporterId())
                .orElseThrow(() -> new NoSuchElementException("해당 ID의 사용자를 찾을 수 없습니다"));

        // 프로젝트 ID 검증
        Project project = projectRepository.findById(request.getProjectId())
                .orElseThrow(() -> new NoSuchElementException("해당 ID의 프로젝트를 찾을 수 없습니다"));

        Issue newIssue = new Issue();
        newIssue.setTitle(request.getTitle());
        newIssue.setDescription(request.getDescription());
        newIssue.setReporter(reporter);
        newIssue.setProject(project);
        
        // 이슈 -> TODO
        newIssue.setIssueStatus(IssueStatus.TODO);

        return issueRepository.save(newIssue);
    }

    // 모든 이슈 조회
    // 여기서는 성능상의 이유로 readOnly만 해줌
    @Transactional(readOnly = true)
    public List<Issue> findIssues() {
        return issueRepository.findAll();
    }



}
