// Unity 2022 LTS URP Reference Script — Milestone 1: Player Input, Camera Toggle & Controller
using UnityEngine;
using UnityEngine.InputSystem;

namespace HaftKhan.Player
{
    [RequireComponent(typeof(CharacterController))]
    public class RostamController : MonoBehaviour
    {
        [Header("Movement & Camera")]
        [SerializeField] private float walkSpeed = 6.4f;
        [SerializeField] private float sprintSpeed = 9.2f;
        [SerializeField] private float gravity = -22f;
        [SerializeField] private float jumpHeight = 1.6f;
        [SerializeField] private Transform cameraPivot;
        [SerializeField] private Transform firstPersonAnchor;
        [SerializeField] private Transform thirdPersonAnchor;

        private CharacterController _cc;
        private Vector2 _moveInput;
        private Vector2 _lookInput;
        private Vector3 _velocity;
        private float _yaw;
        private float _pitch = 16f;
        private bool _isFirstPerson;

        private void Awake() => _cc = GetComponent<CharacterController>();

        public void OnMove(InputValue value) => _moveInput = value.Get<Vector2>();
        public void OnLook(InputValue value) => _lookInput = value.Get<Vector2>();
        public void OnToggleCamera() => _isFirstPerson = !_isFirstPerson;

        public void OnJump()
        {
            if (_cc.isGrounded)
                _velocity.y = Mathf.Sqrt(jumpHeight * -2f * gravity);
        }

        private void Update()
        {
            _yaw += _lookInput.x * 0.22f;
            _pitch = Mathf.Clamp(_pitch - _lookInput.y * 0.18f, -28f, 52f);
            cameraPivot.rotation = Quaternion.Euler(_pitch, _yaw, 0f);

            Vector3 fwd = Quaternion.Euler(0f, _yaw, 0f) * Vector3.forward;
            Vector3 right = Quaternion.Euler(0f, _yaw, 0f) * Vector3.right;
            Vector3 move = (fwd * _moveInput.y + right * _moveInput.x).normalized;

            if (move.sqrMagnitude > 0.01f)
                transform.rotation = Quaternion.Slerp(transform.rotation, Quaternion.LookRotation(move), Time.deltaTime * 12f);

            if (_cc.isGrounded && _velocity.y < 0f) _velocity.y = -2f;
            _velocity.y += gravity * Time.deltaTime;
            _cc.Move((move * walkSpeed + _velocity) * Time.deltaTime);
        }
    }
}
